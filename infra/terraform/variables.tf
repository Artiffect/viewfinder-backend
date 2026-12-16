variable "tenancy_ocid" {
  type = string
}

variable "my_ip" {
  description = "SSH를 허용할 내 공인 IP"
  type        = string
}

variable "ssh_public_key" {
  description = "서버 접속용 공개 키 내용"
  type        = string
}

variable "alert_email" {
  type      = string
  sensitive = true # plan 출력에 이메일이 보이지 않게
}

variable "monitor_public_key" {
  description = "감시 전용 계정의 공개 키(PEM)"
  type        = string
}
