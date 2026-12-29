package invoices

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.TestData.invoice
import db.TestData.invoiceRow
import db.TestData.lateFeeRow
import klite.d
import org.junit.jupiter.api.Test

class InvoiceTest {
  @Test fun `total amount includes vat`() {
    expect(invoice.totalAmount(0.24.d)).toEqual(18.6.d)
  }

  @Test fun `total amount without vat`() {
    expect(invoice.totalAmount(0.d)).toEqual(15.d)
  }

  @Test fun `vat is not added to vat free rows`() {
    val withLateFee = invoice.copy(rows = listOf(invoiceRow, lateFeeRow))
    expect(withLateFee.netAmount).toEqual(25.d)
    expect(withLateFee.taxableAmount).toEqual(15.d)
    expect(withLateFee.totalAmount(0.24.d)).toEqual(28.6.d)
  }

  @Test fun `late fee is added to the total without vat`() {
    val rows = listOf(InvoiceRow("ARCHITECT", 150.d, 2.5.d, 60.d), InvoiceRow("DEVELOPER", 10912.5.d, 291.d, 37.5.d), lateFeeRow.copy(amount = 692.38.d))
    expect(invoice.copy(rows = rows).netAmount).toEqual(11754.88.d)
    expect(invoice.copy(rows = rows).totalAmount(0.24.d)).toEqual(14409.88.d)
  }
}
