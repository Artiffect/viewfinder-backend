terraform {
  required_version = ">= 1.15"
  required_providers {
    oci = {
      source  = "oracle/oci"
      version = "~> 9.16"
    }
  }
}

# 브라우저 로그인(1시간): oci session authenticate --region ap-tokyo-1 --profile-name viewfinder
# 무료 서버는 홈 리전(도쿄)에만 만들 수 있다
provider "oci" {
  auth                = "SecurityToken"
  config_file_profile = "viewfinder"
  region              = "ap-tokyo-1"
}
