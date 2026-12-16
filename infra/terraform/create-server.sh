#!/usr/bin/env bash
# A1 자리가 날 때까지 서버만 5분마다 다시 만들어 본다. 자리 부족이 아닌 오류가 나면 멈춘다
# terraform apply로 나머지를 먼저 만든 뒤 실행: caffeinate -i ./create-server.sh
set -u
cd "$(dirname "$0")" || exit 1

while true; do
  # 로그인은 1시간마다 풀려서 매번 연장한다. 24시간이 지나면 다시 로그인해야 한다
  oci session refresh --profile viewfinder || exit 1

  if out=$(terraform apply -input=false -auto-approve -target=oci_core_instance.main 2>&1); then
    echo "$out"
    exit 0
  fi
  if ! grep -qiE "out of (host )?capacity" <<<"$out"; then
    echo "$out"
    exit 1
  fi

  echo "$(date '+%m-%d %H:%M') 자리 없음. 5분 뒤 다시 시도"
  sleep 300
done
