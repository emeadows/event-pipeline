package domain

import munit.FunSuite
import cats.data.Validated.{Invalid, Valid}

class TransactionValidatorSpec extends FunSuite:

  test("validate returns a valid Transaction for correct input") {
    val raw = RawTransaction(
      id = "tx1",
      customerId = "cust1",
      amount = "12.34",
      timestamp = "2024-10-10T10:00:00Z"
    )

    val result = TransactionValidator.validate(raw)

    result match
      case Valid(tx) =>
        assertEquals(tx.id.value, "tx1")
        assertEquals(tx.customer.value, "cust1")
        assertEquals(tx.amount.value, 1234L)
        assertEquals(
          tx.occurredAt.toString,
          "2024-10-10T10:00:00Z"
        )
      case Invalid(errs) =>
        fail(s"expected valid result, got errors: $errs")
  }

  test("validateId rejects empty ids") {
    val res = TransactionValidator.validateId("")

    res match
      case Invalid(errs) =>
        assertEquals(errs.size, 1)
        assert(
          errs.head.isInstanceOf[InvalidId]
        )
      case Valid(_) =>
        fail("expected invalid id")
  }

  test("validateAmount rejects invalid numbers") {
    val res = TransactionValidator.validateAmount("1O.OO")

    res match
      case Invalid(errs) =>
        assertEquals(errs.size, 1)
        assert(
          errs.head.isInstanceOf[InvalidAmount]
        )
      case Valid(_) =>
        fail("expected invalid amount")
  }

  test("validateTimestamp rejects bad ISO timestamps") {
    val res =
      TransactionValidator.validateTimestamp("not-a-ts")

    res match
      case Invalid(errs) =>
        assertEquals(errs.size, 1)
        assert(
          errs.head.isInstanceOf[InvalidTimestamp]
        )
      case Valid(_) =>
        fail("expected invalid timestamp")
  }

  test("validate accumulates multiple errors") {
    val raw = RawTransaction(
      id = "",
      customerId = "",
      amount = "abc",
      timestamp = "nope"
    )

    val result = TransactionValidator.validate(raw)

    result match
      case Invalid(errs) =>
        assertEquals(errs.size, 4)
        assert(
          errs.exists(_.isInstanceOf[InvalidId])
        )
        assert(
          errs.exists(_.isInstanceOf[InvalidAmount])
        )
        assert(
          errs.exists(_.isInstanceOf[InvalidTimestamp])
        )
      case Valid(_) =>
        fail("expected accumulated validation errors")
  }
