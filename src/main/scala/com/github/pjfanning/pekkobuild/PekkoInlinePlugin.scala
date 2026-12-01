/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.github.pjfanning.pekkobuild

import com.github.pjfanning.pekkobuild.PekkoCorePlugin.autoImport.pekkoCoreProject
import sbt.plugins.JvmPlugin
import sbt._
import sbt.Keys._

object PekkoInlinePlugin extends AutoPlugin {
  override lazy val trigger: PluginTrigger = allRequirements

  override lazy val requires: Plugins = JvmPlugin && PekkoCorePlugin

  object autoImport extends PekkoInlineSettings

  import autoImport._

  private def flagsForScala2(coreProject: Boolean) = {
    val baseInlineFlags = Seq(
      "-opt-inline-from:<sources>",
      "-opt:l:inline"
    )

    if (coreProject)
      baseInlineFlags ++ Seq(
        // Since the Pekko core project doesn't allow for mixing of different versions,
        // i.e. you cannot mix pekko-actor 1.0.0 with pekko-streams 1.0.1 at runtime
        // its safe to do inter sbt project inlining.
        "-opt-inline-from:org.apache.pekko.**"
      )
    else
      baseInlineFlags ++ Seq(
        // These are safe to inline even across modules since they are
        // wrappers for cross compilation that is stable within Pekko core.
        "-opt-inline-from:org.apache.pekko.dispatch.internal.SameThreadExecutionContext**",
        "-opt-inline-from:org.apache.pekko.util.OptionConverters**",
        "-opt-inline-from:org.apache.pekko.util.FutureConverters**",
        "-opt-inline-from:org.apache.pekko.util.FunctionConverters**",
        "-opt-inline-from:org.apache.pekko.util.PartialFunction**",
        "-opt-inline-from:org.apache.pekko.util.JavaDurationConverters**"
      )
  }

  // Optimizer not yet available for Scala3, see https://docs.scala-lang.org/overviews/compiler-options/optimizer.html
  private val flagsForScala3 = Seq()

  private val noInlineProperty = "pekko.no.inline"

  /** Decides whether the Scala 2 optimizer/inliner is enabled by default.
    *
    * The inliner is not safe to use with incremental compilation (see https://github.com/sbt/zinc/issues/537), so it is
    * only enabled by default for CI builds, which start from a clean checkout.
    *
    * @param noInlineProperty
    *   the value of the `pekko.no.inline` system property, if it is set. `false` forces the inliner on and any other
    *   value (including an empty one, as in `-Dpekko.no.inline`) forces it off.
    * @param insideCI
    *   whether sbt detected that it is running in a CI environment, used when the property is not set
    */
  private[pekkobuild] def inlineEnabled(noInlineProperty: Option[String], insideCI: Boolean): Boolean =
    noInlineProperty match {
      case Some(value) => value.trim.equalsIgnoreCase("false")
      case None        => insideCI
    }

  override lazy val globalSettings = Seq(
    pekkoInlineEnabled := {
      val property = sys.props.get(noInlineProperty)
      val enabled  = inlineEnabled(property, insideCI.value)
      val log      = sLog.value
      val reason =
        if (property.isDefined) s"the $noInlineProperty system property is set"
        else if (enabled) "running in CI"
        else "not running in CI"
      if (enabled)
        log.info(s"Scala 2 optimizer/inliner enabled ($reason), to disable use -D$noInlineProperty=true")
      else
        log.info(s"Scala 2 optimizer/inliner disabled ($reason), to enable use -D$noInlineProperty=false")
      enabled
    }
  )

  override lazy val projectSettings = Seq(Compile / scalacOptions ++= {
    if (pekkoInlineEnabled.value) {
      CrossVersion.partialVersion(scalaVersion.value) match {
        case Some((2, n)) if n == 12 | n == 13 =>
          flagsForScala2(pekkoCoreProject.value)
        case Some((3, _)) =>
          flagsForScala3
      }
    } else Seq.empty
  })
}
