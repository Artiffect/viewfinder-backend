# Cloudflare 감시 전용 계정. 키가 새어도 트래픽과 요금 조회, 서버 켜고 끄기만 할 수 있다
resource "oci_identity_user" "monitor" {
  compartment_id = var.tenancy_ocid
  name           = "viewfinder-monitor"
  description    = "Cloudflare Workers monitor"
  email          = var.alert_email # OCI가 필수로 요구한다
}

resource "oci_identity_group" "monitor" {
  compartment_id = var.tenancy_ocid
  name           = "viewfinder-monitor"
  description    = "Cloudflare Workers monitor"
}

resource "oci_identity_user_group_membership" "monitor" {
  user_id  = oci_identity_user.monitor.id
  group_id = oci_identity_group.monitor.id
}

resource "oci_identity_policy" "monitor" {
  compartment_id = var.tenancy_ocid
  name           = "viewfinder-monitor"
  description    = "Read traffic and cost, start and stop the server"
  statements = [
    "Allow group ${oci_identity_group.monitor.name} to read metrics in tenancy where target.metrics.namespace = 'oci_internet_gateway'",
    "Allow group ${oci_identity_group.monitor.name} to read usage-report in tenancy",
    "Allow group ${oci_identity_group.monitor.name} to use instances in tenancy where any {request.permission = 'INSTANCE_READ', request.permission = 'INSTANCE_POWER_ACTIONS'}",
  ]
}

resource "oci_identity_api_key" "monitor" {
  user_id   = oci_identity_user.monitor.id
  key_value = var.monitor_public_key
}

# Cloudflare에 넣을 값
output "monitor_key_id" {
  value = "${var.tenancy_ocid}/${oci_identity_user.monitor.id}/${oci_identity_api_key.monitor.fingerprint}"
}

output "server_id" {
  value = oci_core_instance.main.id
}
