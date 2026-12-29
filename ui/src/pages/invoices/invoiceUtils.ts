import {t} from 'i18n'
import {InvoiceStatus, type InvoiceView} from 'src/api/types'

export const statusLabels = {[InvoiceStatus.CREATED]: t.invoices.created, [InvoiceStatus.SENT]: t.invoices.sent, [InvoiceStatus.PAID]: t.invoices.paid}
export const statusTones = {[InvoiceStatus.CREATED]: 'neutral', [InvoiceStatus.SENT]: 'info', [InvoiceStatus.PAID]: 'success'} as const

export function amount(invoiceView: InvoiceView): number {
  return invoiceView.invoice.rows?.reduce((sum, row) => sum + row.amount, 0) ?? 0
}

export function totalAmount(invoiceView: InvoiceView): number {
  return amount(invoiceView) * (1 + (invoiceView.vat ?? 0))
}

export function paidAmount(invoiceView: InvoiceView): number {
  const paid = invoiceView.invoice.paidAmount ?? 0
  return invoiceView.invoice.status === InvoiceStatus.PAID ? Math.max(paid, totalAmount(invoiceView)) : paid
}

export function remainingAmount(invoiceView: InvoiceView): number {
  return Math.max(0, totalAmount(invoiceView) - paidAmount(invoiceView))
}

export type CustomerBreakdown = {customerName: string, total: number, projects: {projectName: string, total: number}[]}

export function groupByCustomer(invoices: InvoiceView[]): CustomerBreakdown[] {
  const customers = new Map<string, CustomerBreakdown>()
  for (const i of invoices) {
    const amt = remainingAmount(i)
    let customer = customers.get(i.customerName)
    if (!customer) {
      customer = {customerName: i.customerName, total: 0, projects: []}
      customers.set(i.customerName, customer)
    }
    customer.total += amt
    let project = customer.projects.find(p => p.projectName === i.projectName)
    if (!project) {
      project = {projectName: i.projectName, total: 0}
      customer.projects.push(project)
    }
    project.total += amt
  }
  return [...customers.values()].sort((a, b) => a.customerName.localeCompare(b.customerName))
}
