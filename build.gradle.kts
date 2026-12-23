plugins {
    id("com.possible-triangle.neoforge")
}

evaluationDependsOn(":common")

val moonlight_version: String by extra

dependencies {
    compileOnly(rootProject.project(":common").sourceSets["main"].output)
    modImplementation("net.mehvahdjukaar:moonlight-neoforge:${moonlight_version}")
    modCompileOnly("maven.modrinth:sable:fg9dTRz9") // 2.0.6
    modCompileOnly("dev.simulated_team.simulated:simulated-neoforge-1.21.1:1.3.2") { isTransitive = false }
    modCompileOnly("maven.modrinth:create:UjX6dr61") // 6.0.10
    compileOnly("net.createmod.ponder:ponder-neoforge:1.0.87+mc1.21.1") { isTransitive = false }
    compileOnly("dev.engine-room.flywheel:flywheel-neoforge-api-1.21.1:1.0.6")
    compileOnly("dev.engine-room.flywheel:flywheel-neoforge-1.21.1:1.0.6") { isTransitive = false }
    compileOnly("dev.ryanhcode.sable-companion:sable-companion-common-1.21.1:1.6.0")
}

upload {
    curseforge {
        projectId.set("1889739")
        dependencies {
            required("selene")
            required("cameramod")
            required("create")
            required("create-aeronautics")
        }
    }
    //or it would publish on vistas page
    modrinth {
        projectId.set(null as String?)
    }
    forEach {
        changelog = file("changelog.md").readText()
        versionName = "${mod.id.get()}-${mod.version.get()}-neoforge"
    }
}

//publish all is just for vista
if (gradle.startParameter.taskNames.any { it.endsWith("buildAndPublishAll") }) {
    tasks.matching { it.name == "curseforge" || it.name == "modrinth" || it.name.startsWith("publish") }
        .configureEach { enabled = false }
}
