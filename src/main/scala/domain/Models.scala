package domain

import java.time.{Instant, LocalDate}

final case class Money(value: Long)

final case class CustomerId(value: String)

final case class TransactionId(value: String)

final case class Transaction(
    id: TransactionId,
    customer: CustomerId,
    amount: Money,
    occurredAt: Instant
)

final case class DailyMetrics(
    customer: CustomerId,
    date: LocalDate,
    totalAmount: Money,
    count: Long
)
