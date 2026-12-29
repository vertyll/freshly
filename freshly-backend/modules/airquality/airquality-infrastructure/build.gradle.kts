plugins {
    id("freshly.infrastructure-layer")
}

dependencies {
    api(project(":modules:airquality:airquality-application"))

    implementation(libs.jackson.annotations)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)
}
