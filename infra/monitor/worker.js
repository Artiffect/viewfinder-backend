// 1시간마다 OCI에서 이번 달 트래픽과 요금을 확인하고, 트래픽이 8TB를 넘으면 서버를 끈다
const REGION = "ap-tokyo-1";
const IAAS = `iaas.${REGION}.oraclecloud.com`;
const TB = 1e12;
const WARN_AT = 5 * TB;
const STOP_AT = 8 * TB; // 무료는 10TB. 확인이 늦는 동안 나갈 양(1시간에 약 1TB)을 남겨 둔다

export default {
  async scheduled(event, env) {
    try {
      await check(new Date(event.scheduledTime), env);
    } catch (error) {
      console.error(error); // 텔레그램까지 실패해도 원인은 로그에 남긴다
      await send(env, `감시 실패: ${error.message}\n트래픽이 많아도 서버를 끄지 못할 수 있어요.`);
      throw error;
    }
  },
};

async function check(now, env) {
  const oci = await ociClient(env);
  const month = now.toISOString().slice(0, 7);
  const start = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth()));
  const end = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() + 1));

  // 요금 조회가 실패해도 서버는 꺼지도록 트래픽부터 처리한다
  const bytes = await sentBytes(oci, start, now);
  const traffic = `이번 달 트래픽 ${(bytes / 1e9).toFixed(1)}GB / 10,000GB`;
  if (bytes >= STOP_AT) {
    if (await stopServer(oci, env.SERVER_ID)) {
      await send(env, `서버를 끄는 중이에요. ${traffic}\n이번 달에는 다시 켜도 1시간 안에 또 꺼져요.`);
    }
  } else if (bytes >= WARN_AT) {
    await sendOnce(env, `traffic-${month}`, `트래픽이 많아요. ${traffic}\n8,000GB가 되면 서버를 꺼요.`);
  }

  const cost = await monthCost(oci, start, end);
  if (cost.amount >= 0.01) {
    await sendOnce(env, `cost-${month}`, `요금이 생겼어요. 이번 달 ${cost.text}`);
  }

  // 한국 시간 오전 9시. 이 메시지가 안 오면 감시가 멈춘 것이다
  if (now.getUTCHours() === 0) {
    // 8TB가 되어서야 서버 번호나 권한이 틀린 걸 알면 늦으니 매일 확인한다
    const { lifecycleState } = await getServer(oci, env.SERVER_ID);
    await send(env, `감시 중이에요.\n서버 상태 ${lifecycleState}\n${traffic}\n이번 달 요금 ${cost.text}`);
  }
}

async function sentBytes(oci, start, now) {
  const path = `/20180401/metrics/actions/summarizeMetricsData?compartmentId=${oci.tenancy}`;
  const series = await oci.request("POST", `telemetry.${REGION}.oraclecloud.com`, path, {
    namespace: "oci_internet_gateway",
    query: "BytesToIgw[1h].sum()",
    resolution: "1h", // 쿼리 간격과 같아야 같은 트래픽을 겹쳐 세지 않는다
    startTime: start.toISOString(),
    endTime: now.toISOString(),
  });
  return series.flatMap((s) => s.aggregatedDatapoints).reduce((sum, point) => sum + point.value, 0);
}

async function monthCost(oci, start, end) {
  const { items } = await oci.request("POST", `usageapi.${REGION}.oci.oraclecloud.com`, "/20200107/usage", {
    tenantId: oci.tenancy,
    timeUsageStarted: start.toISOString(),
    timeUsageEnded: end.toISOString(),
    granularity: "MONTHLY",
    queryType: "COST",
  });
  const amount = items.reduce((sum, item) => sum + Number(item.computedAmount ?? 0), 0);
  const currency = items.find((item) => item.currency?.trim())?.currency ?? "";
  return { amount, text: `${amount.toFixed(2)} ${currency}`.trim() };
}

function getServer(oci, id) {
  return oci.request("GET", IAAS, `/20160918/instances/${id}`);
}

async function stopServer(oci, id) {
  const server = await getServer(oci, id);
  if (server.lifecycleState !== "RUNNING") return false;
  // DB가 정리하고 끝나도록 정상 종료한다. 15분 안에 안 꺼지면 OCI가 강제로 끈다
  await oci.request("POST", IAAS, `/20160918/instances/${id}?action=SOFTSTOP`);
  return true;
}

async function ociClient(env) {
  const pem = env.OCI_PRIVATE_KEY.replace(/-----[^-]+-----|\s/g, "");
  const key = await crypto.subtle.importKey(
    "pkcs8",
    Uint8Array.from(atob(pem), (c) => c.charCodeAt(0)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );

  // https://docs.oracle.com/en-us/iaas/Content/API/Concepts/signingrequests.htm
  async function request(method, host, path, data) {
    const signed = {
      "(request-target)": `${method.toLowerCase()} ${path}`,
      host,
      "x-date": new Date().toUTCString(),
    };
    let body;
    if (method === "POST") {
      body = new TextEncoder().encode(data ? JSON.stringify(data) : "");
      signed["x-content-sha256"] = base64(await crypto.subtle.digest("SHA-256", body));
      signed["content-type"] = "application/json";
      signed["content-length"] = String(body.length);
    }
    const text = Object.entries(signed).map(([name, value]) => `${name}: ${value}`).join("\n");
    const signature = base64(await crypto.subtle.sign(key.algorithm.name, key, new TextEncoder().encode(text)));

    const { "(request-target)": _, host: __, ...headers } = signed;
    headers.authorization =
      `Signature version="1",keyId="${env.OCI_KEY_ID}",algorithm="rsa-sha256",` +
      `headers="${Object.keys(signed).join(" ")}",signature="${signature}"`;
    const response = await fetch(`https://${host}${path}`, { method, headers, body });
    if (!response.ok) throw new Error(`OCI ${host.split(".")[0]} ${response.status}`);
    return response.json();
  }

  return { request, tenancy: env.OCI_KEY_ID.split("/")[0] };
}

async function sendOnce(env, key, text) {
  if (await env.STATE.get(key)) return;
  await send(env, text);
  await env.STATE.put(key, "sent");
}

async function send(env, text) {
  const response = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_TOKEN}/sendMessage`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ chat_id: env.TELEGRAM_CHAT_ID, text }),
  });
  if (!response.ok) throw new Error(`텔레그램 ${response.status}`);
}

function base64(buffer) {
  return btoa(String.fromCharCode(...new Uint8Array(buffer)));
}
