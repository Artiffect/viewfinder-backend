locals {
  # 통째로 막는 유료 서비스
  blocked_families = [
    "ai-generative",
    "api-gateway",
    "big-data",
    "block-storage",
    "cloudguard",
    "compute",
    "compute-core",
    "compute-memory",
    "container-engine",
    "data-integration",
    "data-science",
    "database",
    "digital-media",
    "email-delivery",
    "filesystem",
    "goldengate",
    "health-checks",
    "integration",
    "java-management",
    "kms",
    "lustrefilestorage",
    "notifications",
    "object-storage",
    "oci-kafka",
    "streaming",
    "waas",
  ]
}

# 할당량이 없는 서비스(로드 밸런서, MySQL 등)와 나가는 트래픽은 막지 못한다
resource "oci_limits_quota" "free_only" {
  compartment_id = var.tenancy_ocid
  name           = "free-only"
  description    = "Allow Always Free resources only"

  # 같은 자원은 뒤에 쓴 문장이 앞 문장을 덮으므로, 모두 막은 뒤 무료 한도만 연다
  statements = concat(
    [for family in local.blocked_families : "zero ${family} quotas in tenancy"],
    [
      # dns를 통째로 막으면 네트워크가 쓰는 내부 DNS까지 막힌다
      "zero dns quota global-zone-count in tenancy",
      "zero dns quota steering-policy-count in tenancy",

      "set compute-core quota standard-a1-core-count to 2 in tenancy where request.region = ap-tokyo-1",
      "set compute-memory quota standard-a1-memory-count to 12 in tenancy where request.region = ap-tokyo-1",
      "set block-storage quota total-storage-gb to 200 in tenancy where request.region = ap-tokyo-1",
      "set block-storage quota backup-count to 5 in tenancy where request.region = ap-tokyo-1",
    ],
  )
}
