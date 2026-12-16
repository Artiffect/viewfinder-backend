# 막는 건 quota.tf가 한다. 여기서는 그래도 요금이 생기면 메일로 알린다. 금액 단위는 계정의 결제 통화
# 계정 전체를 보는 예산은 하나만 만들 수 있어서, 콘솔에서 만들어 둔 것을 terraform import로 가져와 쓴다
resource "oci_budget_budget" "monthly" {
  compartment_id = var.tenancy_ocid
  display_name   = "cost-alert"
  description    = "월 $5 초과 시 알림"
  amount         = 5
  reset_period   = "MONTHLY"
  target_type    = "COMPARTMENT"
  targets        = [var.tenancy_ocid]
}

# 5까지 기다리지 않고 요금이 생기자마자 메일을 보낸다
resource "oci_budget_alert_rule" "first_charge" {
  budget_id      = oci_budget_budget.monthly.id
  display_name   = "first-charge"
  type           = "ACTUAL"
  threshold      = 0.01
  threshold_type = "ABSOLUTE"
  recipients     = var.alert_email
}
