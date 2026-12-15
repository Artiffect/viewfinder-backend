rootProject.name = "viewfinder-backend"

include("boot", "common")

listOf("member", "shot", "community", "notification").forEach {
    include(it)
    project(":$it").projectDir = file("modules/$it")
}
