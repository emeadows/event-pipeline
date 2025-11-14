package config

import cats.effect.IO
import pureconfig.ConfigSource
import pureconfig.ConfigReader
import pureconfig.generic.derivation.default.*

final case class AppConfig(
    input: InputConfig,
    output: OutputConfig
) derives ConfigReader

final case class InputConfig(
    path: String
) derives ConfigReader

final case class OutputConfig(
    path: String
) derives ConfigReader

object AppConfig:

  /** Load AppConfig from the default config source which can be overridden for testing. */
  def load(source: ConfigSource = ConfigSource.default): IO[AppConfig] =
    IO.fromEither(
      source
        .load[AppConfig]
        .left
        .map(f => new RuntimeException(f.prettyPrint()))
    )
