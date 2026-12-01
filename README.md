# sbt-pekko-build

Copies 2 features from different Pekko repos that are useful to share around our other Pekko repos.

* PekkoDependency has code to get latest release and snapshot versions for core Pekko jars
* Mima builds on sbt-mima-plugin and provides support for looking up exclude files in `mima-filters` directories.
    - see https://github.com/apache/pekko/blob/main/CONTRIBUTING.md#binary-compatibility
    - MiMa compares against `1.0.0` by default; change this with `ThisBuild / pekkoMimaPreviousVersion := "1.1.0"` (or per project)
 
v0.3.0 and above also contains an autoplugin that enables Scala compile inlining (Scala 2 only). This behaviour cannot be enabled on any Pekko 1.0.x module.

The inliner is not safe to use with incremental compilation (see [sbt/zinc#537](https://github.com/sbt/zinc/issues/537)):
after a change to a method body, callers in other source files can keep the old body that was inlined into them
until the next clean build. It also uses a lot more CPU and memory. So in versions after v0.5.0, the default depends on where the build runs:

* in CI builds (sbt's `insideCI` setting is true, e.g. GitHub Actions), inlining is enabled
* everywhere else (e.g. local development builds), inlining is disabled

The `pekko.no.inline` system property overrides the default:

* `sbt -Dpekko.no.inline=false` forces inlining on. Use this, starting from a clean build, when building release
  artifacts by hand or when verifying that a release build is reproducible, so that the jars match the ones built in CI.
* `sbt -Dpekko.no.inline` (or `-Dpekko.no.inline=true`) forces inlining off, including in CI.

On 1.0.x branches and on main branch if we haven't forked a 1.0.x branch yet, we must set:
```
ThisBuild / pekkoInlineEnabled := false
```


## PekkoDependency

This is usable as is in v0.2.x but in v0.3.0 and above, you need to add a file to your `project` dir like [PekkoCoreDependency.scala](https://github.com/apache/incubator-pekko-http/pull/418/files#diff-1f66132a50db37ce33500827316ccde362d7ac385333d98eca70659b7b8edd55)

* defaults to `1.0.0` because we want to maintain compatibility with all Pekko 1 releases
* `-Dpekko.build.pekko.version=latest-release` will find latest release regardless of version number (December 2023 - this evals to `1.0.2`)
* `-Dpekko.build.pekko.version=main` will find latest snapshot for `main` branch (December 2023 - this evals to `1.1.0-M0+...-SNAPSHOT`)
* `-Dpekko.build.pekko.version=1.0.x` will find latest snapshot for `1.0.x` branch
* `-Dpekko.build.pekko.version=1.1.x` will find latest snapshot for `1.1.x` branch
* `-Dpekko.build.pekko.version=1.2.x` will find latest snapshot for `1.2.x` branch
* `-Dpekko.build.pekko.version=1.3.x` will find latest snapshot for `1.3.x` branch
* `-Dpekko.build.pekko.version=1.4.x` will find latest snapshot for `1.4.x` branch
* `-Dpekko.build.pekko.version=1.5.x` will find latest snapshot for `1.5.x` branch
* `-Dpekko.build.pekko.version=1.6.x` will find latest snapshot for `1.6.x` branch
* `-Dpekko.build.pekko.version=1.7.x` will find latest snapshot for `1.7.x` branch
* `-Dpekko.build.pekko.version=1.8.x` will find latest snapshot for `1.8.x` branch
* `-Dpekko.build.pekko.version=1.9.x` will find latest snapshot for `1.9.x` branch
* `-Dpekko.build.pekko.version=1.x` will find latest snapshot for `1.x` branches
* `-Dpekko.build.pekko.version=2.0.x` will find latest snapshot for `2.0.x` branch
* `-Dpekko.build.pekko.version=2.1.x` will find latest snapshot for `2.1.x` branch
* `-Dpekko.build.pekko.version=2.x` will find latest snapshot for `2.x` branches

`-Dpekko.build.pekko.http.version` works for pekko-http.
Other modules like `grpc` are supported with similar system properties.

