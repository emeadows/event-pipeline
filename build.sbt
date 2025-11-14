ThisBuild / scalaVersion := "3.5.0"

ThisBuild / organization := "com.example"
ThisBuild / version      := "0.1.0-SNAPSHOT"

Compile / scalafmtOnCompile := true
Test    / scalafmtOnCompile := true


lazy val root = (project in file("."))
  .settings(
    name := "event-pipeline",
    libraryDependencies ++= Seq(
      "org.typelevel" %% "cats-core" % "2.12.0",
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "co.fs2" %% "fs2-core" % "3.10.2",
      "co.fs2" %% "fs2-io" % "3.10.2",
      "org.typelevel" %% "log4cats-slf4j" % "2.7.0",
      "com.github.pureconfig" %%
        "pureconfig-core" % "0.17.9",
      "io.circe" %% "circe-core" % "0.14.9",
      "io.circe" %% "circe-generic" % "0.14.9",
      "io.circe" %% "circe-parser" % "0.14.9",
      "ch.qos.logback" % "logback-classic" % "1.5.8",
      "org.typelevel" %% "munit-cats-effect-3" %
        "1.0.7" % Test
    ),
    testFrameworks += new TestFramework("munit.Framework")
  )
