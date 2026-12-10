## Rules

- `project.group` of `:prayertimes` must equal `GROUP` in `gradle.properties`. Check any change to the published coordinates with an `includeBuild` consumer build, not only `publishToMavenLocal`, because composite builds match on `project.group` and the publish plugin does not set it.
