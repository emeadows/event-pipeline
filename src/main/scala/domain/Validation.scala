package domain

import java.time.Instant
import cats.data.ValidatedNel
import cats.syntax.all.*

final case class RawTransaction(
    id: String,
    customerId: String,
    amount: String,
    timestamp: String
)

object TransactionValidator:

  /** Validate a raw row into a Transaction. */
  def validate(
      raw: RawTransaction
  ): ValidatedNel[ValidationError, Transaction] =
    (
      validateId(raw.id).map(TransactionId.apply),
      validateId(raw.customerId).map(CustomerId.apply),
      validateAmount(raw.amount),
      validateTimestamp(raw.timestamp)
    ).mapN(Transaction.apply)

  /** Validate that an id is non empty. */
  def validateId(
      value: String
  ): ValidatedNel[ValidationError, String] =
    if value.trim.nonEmpty then value.validNel
    else InvalidId("Id is empty").invalidNel

  /** Validate and parse a monetary amount. */
  def validateAmount(
      value: String
  ): ValidatedNel[ValidationError, Money] =
    Either
      .catchOnly[NumberFormatException](BigDecimal(value))
      .leftMap(_ => InvalidAmount(s"Bad amount: $value"))
      .flatMap { d =>
        if d.scale <= 2 then Right(Money((d * 100).toLong))
        else Left(InvalidAmount(s"Too many decimals: $value"))
      }
      .toValidatedNel

  /** Validate and parse an ISO-8601 timestamp. */
  def validateTimestamp(
      value: String
  ): ValidatedNel[ValidationError, Instant] =
    Either
      .catchOnly[Exception](Instant.parse(value))
      .leftMap(_ => InvalidTimestamp(s"Bad ts: $value"))
      .toValidatedNel
