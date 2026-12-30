plugins {
    id("com.possible-triangle.neoforge")
}

evaluationDependsOn(":common")

val moonlight_version: String by extra
mod {
    additional.add("vista_min_version")
}

dependencies {
    compileOnly(rootProject.project(":common").sourceSets["main"].output)
    modImplementation("net.mehvahdjukaar:moonlight-neoforge:${moonlight_version}")
    modCompileOnly("maven.modrinth:sable:vmXpTRHT") // 2.0.7
    modCompileOnly("dev.simulated_team.simulated:simulated-neoforge-1.21.1:1.3.2") { isTransitive = false }
    modCompileOnly("maven.modrinth:create:UjX6dr61") // 6.0.10
    modCompileOnly("net.mehvahdjukaar:supplementaries-neoforge:1.21.1-4.1.0") { isTransitive = false }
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
            required("vista")
            required("create")
            required("create-aeronautics")
            required("veil-bonk")
        }
    }
    modrinth {
        projectId.set("vista-aero")
        dependencies {
            required("moonlight")
            required("vista_tv")
            required("create")
            required("create-aeronautics")
            required("veil-bonk")
        }
    }
    forEach {
        changelog = file("changelog.md").readText()
        versionName = "${mod.id.get()}-${mod.version.get()}-neoforge"
    }
}

val publishTasks = tasks.matching { it.name == "curseforge" || it.name == "modrinth" || it.name.startsWith("publish") }

tasks.register("buildAndPublishAll") {
    group = "build"
    dependsOn("build", "curseforge", "modrinth", "publish")
}
publishTasks.configureEach { mustRunAfter("build") }

val isVistaRelease = gradle.startParameter.currentDir != projectDir &&
        gradle.startParameter.taskNames.any { it.removePrefix(":") == "buildAndPublishAll" }
if (isVistaRelease) publishTasks.configureEach { enabled = false }
