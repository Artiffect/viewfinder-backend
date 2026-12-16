data "oci_identity_availability_domains" "all" {
  compartment_id = var.tenancy_ocid
}

data "oci_core_images" "ubuntu" {
  compartment_id           = var.tenancy_ocid
  operating_system         = "Canonical Ubuntu"
  operating_system_version = "24.04"
  shape                    = "VM.Standard.A1.Flex"
  sort_by                  = "TIMECREATED"
  sort_order               = "DESC"
}

# 무료 한도(2 OCPU / 12GB)를 이 한 대가 모두 쓴다
resource "oci_core_instance" "main" {
  compartment_id      = var.tenancy_ocid
  availability_domain = data.oci_identity_availability_domains.all.availability_domains[0].name
  display_name        = "viewfinder"
  shape               = "VM.Standard.A1.Flex"

  shape_config {
    ocpus         = 2
    memory_in_gbs = 12
  }

  source_details {
    source_type             = "image"
    source_id               = data.oci_core_images.ubuntu.images[0].id
    boot_volume_size_in_gbs = 50
    boot_volume_vpus_per_gb = 10 # 기본 성능. 올리면 요금이 늘어난다
  }

  create_vnic_details {
    subnet_id        = oci_core_subnet.main.id
    assign_public_ip = true
  }

  # 앱의 허점으로 서버 내부 정보를 빼내기 쉬운 옛 주소(IMDSv1)를 끈다
  instance_options {
    are_legacy_imds_endpoints_disabled = true
  }

  metadata = {
    ssh_authorized_keys = var.ssh_public_key
  }

  depends_on = [oci_limits_quota.free_only]

  # 새 Ubuntu 이미지가 나와도 다시 만들지 않는다. 지우면 A1 자리를 다시 못 얻을 수 있다
  lifecycle {
    prevent_destroy = true
    ignore_changes  = [source_details[0].source_id]
  }
}

output "server_ip" {
  value = oci_core_instance.main.public_ip
}
