package config

import cats.effect.IO
import munit.CatsEffectSuite
import pureconfig.ConfigSource

class AppConfigSpec extends CatsEffectSuite:

  test("Load config successfully from a valid config") {
    val hocon =
      """
        |input {
        |  path = "data/input/test.csv"
        |}
        |
        |output {
        |  path = "data/output/test.jsonl"
        |}
        |""".stripMargin

    val source = ConfigSource.string(hocon)

    AppConfig.load(source).map { cfg =>
      assertEquals(cfg.input.path, "data/input/test.csv")
      assertEquals(cfg.output.path, "data/output/test.jsonl")
    }
  }

  test("load fails with a helpful exception for invalid config.") {
    val badHocon =
      """
        |input {
        |  path = "data/input/test.csv"
        |}
        |""".stripMargin

    val source = ConfigSource.string(badHocon)

    AppConfig
      .load(source)
      .attempt
      .map { result =>
        assert(result.isLeft, "expected load to fail")
        val ex = result.left.get
        assert(
          ex.getMessage.contains("output"),
          s"unexpected message: ${ex.getMessage}"
        )
      }
  }
