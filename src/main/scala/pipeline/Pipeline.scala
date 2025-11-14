package pipeline

import algebra.{MetricsSink, TransactionSource}
import cats.effect.IO
import cats.syntax.all.*
import domain.{RawTransaction, Transaction, TransactionValidator}
import fs2.Stream
import org.typelevel.log4cats.slf4j.Slf4jLogger
import services.Aggregator

/** Build the end-to-end transaction pipeline. */
object Pipeline {

  private val logger = Slf4jLogger.getLogger[IO]

  /** Build the processing stream from source to sink. */
  def stream(
      source: TransactionSource[IO],
      sink: MetricsSink[IO]
  ): Stream[IO, Unit] =
    source.stream
      .drop(1)
      .filter(_.trim.nonEmpty)
      .evalMap(parseRow)
      .unNone
      .evalMap(validateRow)
      .unNone
      .chunkN(1024)
      .evalMap { chunk =>
        val list = chunk.toList
        val metrics = Aggregator.aggregate(list)
        sink.write(metrics)
      }

  /** Parse a CSV line into a RawTransaction. */
  def parseRow(line: String): IO[Option[RawTransaction]] =
    IO {
      val cols = line.split(",").map(_.trim)
      if cols.length < 4 || cols.forall(_.isEmpty) then None
      else
        Some(
          RawTransaction(
            cols(0),
            cols(1),
            cols(2),
            cols(3)
          )
        )
    }

  /** Validate and log errors, returning an optional Transaction. */
  def validateRow(
      raw: RawTransaction
  ): IO[Option[Transaction]] =
    TransactionValidator
      .validate(raw)
      .leftMap { errors =>
        errors.toList.traverse_(e => logger.warn(s"Validation error: $e for $raw"))
      }
      .fold(
        errLog => errLog.as(None),
        tx => IO.pure(Some(tx))
      )
}
