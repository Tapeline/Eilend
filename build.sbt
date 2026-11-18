ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "3.3.8"

lazy val root = (project in file("."))
  .settings(
    name := "Eilend",
    idePackagePrefix := Some("dev.tapeline.eilend")
  )

libraryDependencies += "com.lihaoyi" %% "pprint" % "0.9.0"
