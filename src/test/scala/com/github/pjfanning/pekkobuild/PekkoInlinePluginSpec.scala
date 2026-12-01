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

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class PekkoInlinePluginSpec extends AnyWordSpec with Matchers {
  import PekkoInlinePlugin.inlineEnabled

  "PekkoInlinePlugin" should {
    "enable inlining by default only when running in CI" in {
      inlineEnabled(noInlineProperty = None, insideCI = true) shouldBe true
      inlineEnabled(noInlineProperty = None, insideCI = false) shouldBe false
    }
    "disable inlining when pekko.no.inline is set, even in CI" in {
      for (value <- Seq("", "true", "TRUE", "yes"); ci <- Seq(true, false))
        withClue(s"pekko.no.inline=[$value] insideCI=$ci: ") {
          inlineEnabled(Some(value), ci) shouldBe false
        }
    }
    "force inlining on when pekko.no.inline is false, even outside CI" in {
      for (value <- Seq("false", "FALSE", " false "); ci <- Seq(true, false))
        withClue(s"pekko.no.inline=[$value] insideCI=$ci: ") {
          inlineEnabled(Some(value), ci) shouldBe true
        }
    }
  }
}
