resource "oci_core_vcn" "main" {
  compartment_id = var.tenancy_ocid
  display_name   = "viewfinder"
  cidr_blocks    = ["10.0.0.0/16"]
}

resource "oci_core_internet_gateway" "main" {
  compartment_id = var.tenancy_ocid
  vcn_id         = oci_core_vcn.main.id
  display_name   = "viewfinder"
}

resource "oci_core_default_route_table" "main" {
  manage_default_resource_id = oci_core_vcn.main.default_route_table_id

  route_rules {
    destination       = "0.0.0.0/0"
    network_entity_id = oci_core_internet_gateway.main.id
  }
}

# 기본 규칙은 SSH를 모두에게 열어 두므로 덮어쓴다
resource "oci_core_default_security_list" "main" {
  manage_default_resource_id = oci_core_vcn.main.default_security_list_id

  egress_security_rules {
    destination = "0.0.0.0/0"
    protocol    = "all"
  }

  ingress_security_rules {
    source   = "${var.my_ip}/32"
    protocol = "6" # TCP

    tcp_options {
      min = 22
      max = 22
    }
  }

  # 큰 응답이 중간에 끊기지 않게 하는 신호(Path MTU). 기본 규칙에 있던 것을 유지한다
  ingress_security_rules {
    source   = "0.0.0.0/0"
    protocol = "1" # ICMP

    icmp_options {
      type = 3
      code = 4
    }
  }
}

resource "oci_core_subnet" "main" {
  compartment_id = var.tenancy_ocid
  vcn_id         = oci_core_vcn.main.id
  display_name   = "viewfinder"
  cidr_block     = "10.0.0.0/24"
}
