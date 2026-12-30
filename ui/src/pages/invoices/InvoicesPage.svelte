<script lang="ts">
  import {formatAmount, formatDate, lang, t} from 'i18n'
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import SortableTable from 'src/components/SortableTable.svelte'
  import {type Invoice, type InvoiceId, InvoiceStatus, type InvoiceView, type LocalDate} from 'src/api/types'
  import api from 'src/api/api'
  import Button from 'src/components/Button.svelte'
  import Badge from 'src/components/Badge.svelte'
  import Stat from 'src/components/Stat.svelte'
  import Dropdown from 'src/components/Dropdown.svelte'
  import {showToast} from 'src/stores/toasts'
  import {debi, debiInvoicesUrl} from 'src/stores/debi'
  import Icon from 'src/icons/Icon.svelte'
  import Modal from 'src/components/Modal.svelte'
  import InvoiceForm from 'src/pages/invoices/InvoiceForm.svelte'
  import CheckboxField from 'src/forms/CheckboxField.svelte'
  import BreakdownModal from 'src/pages/invoices/BreakdownModal.svelte'
  import {paidAmount, remainingAmount, statusLabels, statusTones, totalAmount} from 'src/pages/invoices/invoiceUtils'
  import Form from 'src/forms/Form.svelte'
  import NumberField from 'src/forms/NumberField.svelte'

  const todayStr = new Date().toISOString().slice(0, 10)

  let invoices: InvoiceView[]
  let invoiceToEdit: Invoice | false = false
  let invoiceToPay: InvoiceView | false = false
  let paymentAmount = 0
  let showPaid = false
  let breakdown: 'unpaid' | 'overdue' | false = false

  async function load(showPaid: boolean) {
    const params = new URLSearchParams()
    if (showPaid) params.append('showPaid', 'true')
    invoices = await api.get(`invoices?${params}`)
  }

  $: load(showPaid)

  async function del(id: InvoiceId) {
    if (confirm(t.general.deleteConfirm)) {
      const res = await api.delete(`invoices/${id}`)
      if (res) {
        invoices = invoices.filter(i => i.invoice.id !== id)
        showToast(`${t.general.deleted}: ${t.invoices.invoice} #${id}`)
      }
    }
  }

  async function setStatus(invoiceView: InvoiceView, status: InvoiceStatus) {
    if (confirm(`${t.invoices.setInvoiceStatusTo} "${statusLabels[status]}"?`)) {
      const res = await api.post(`invoices/${invoiceView.invoice.id}/status`, `"${status}"`)
      if (res) {
        invoices = invoices.map(i => i.invoice.id === invoiceView.invoice.id ? {...i, invoice: {...i.invoice, status}} : i)
        showToast(`${t.general.statusSetTo}: ${statusLabels[status]}`)
      }
    }
  }

  function formatDateMonth(date: LocalDate) {
    return new Date(date).toLocaleDateString(lang, {year: 'numeric', month: 'short'})
  }

  function isOverdue(invoice: InvoiceView): boolean {
    return invoice.invoice.dueDate < todayStr && invoice.invoice.status !== InvoiceStatus.PAID && remainingAmount(invoice) > 0
  }

  $: unpaid = invoices?.filter(i => i.invoice.status !== InvoiceStatus.PAID && remainingAmount(i) > 0) ?? []
  $: overdue = unpaid.filter(isOverdue)
  $: unpaidTotal = unpaid.sum(remainingAmount)
  $: overdueTotal = overdue.sum(remainingAmount)
  $: breakdownInvoices = breakdown === 'overdue' ? overdue : unpaid

  function openPayment(invoice: InvoiceView) {
    invoiceToPay = invoice
    paymentAmount = paidAmount(invoice)
  }

  async function savePayment() {
    if (!invoiceToPay) return
    const saved = await api.post<Invoice>(`invoices/${invoiceToPay.invoice.id}/paidAmount`, JSON.stringify(paymentAmount))
    invoices = invoices.map(i => i.invoice.id === saved.id ? {...i, invoice: saved} : i)
    invoiceToPay = false
    showToast(t.general.saved)
  }

  function onInvoiceSaved(invoice: Invoice) {
    invoices = invoices.map(i => i.invoice.id === invoice.id ? {...i, invoice} : i)
    invoiceToEdit = false
  }
</script>

<MainPageLayout title={t.invoices.title}>
  <svelte:fragment slot="after-title">
    {#if $debi?.enabled}
      <a class="btn primary" href={debiInvoicesUrl($debi)} target="_blank"><Icon name="external-link"/>{t.debi.open}</a>
    {/if}
  </svelte:fragment>
  <svelte:fragment slot="toolbar">
    <CheckboxField label={t.invoices.showPaid} bind:checked={showPaid}/>
  </svelte:fragment>

  <div class="stats mb-6 grid-cols-1 sm:grid-cols-3">
    <Stat label={t.invoices.openInvoices} value={unpaid.length}/>
    <Stat label={t.invoices.unpaid} value={formatAmount(unpaidTotal)} onclick={() => breakdown = 'unpaid'}>
      <Icon slot="label" name="chevron-right" class="size-3.5 text-stone-400"/>
    </Stat>
    <Stat label={t.invoices.overdue} value={formatAmount(overdueTotal)} tone={overdueTotal > 0 ? 'danger' : ''}
          onclick={overdueTotal > 0 ? () => breakdown = 'overdue' : undefined}>
      <svelte:fragment slot="label">{#if overdueTotal > 0}<Icon name="chevron-right" class="size-3.5 text-stone-400"/>{/if}</svelte:fragment>
    </Stat>
  </div>

  <SortableTable items={invoices} columns={[
    ['#', i => i.invoice.id],
    [t.invoices.project, i => `${i.projectName} ${i.customerName}`],
    [t.invoices.issued, i => i.invoice.date],
    [t.invoices.dueDate, i => i.invoice.dueDate],
    [t.invoices.amountWithVat, i => totalAmount(i)],
    [t.invoices.remainingAmount, i => remainingAmount(i)],
    [t.general.status, i => i.invoice.status],
    ''
  ]} rightAlign={[t.invoices.amountWithVat, t.invoices.remainingAmount]} let:item={i}>
    {@const overdueInvoice = isOverdue(i)}
    <tr>
      <td class="w-px whitespace-nowrap">
        <a href="/invoices/{i.invoice.id}" target="_blank" class="font-medium tabular-nums text-ink hover:underline hover:underline-offset-4">{i.invoice.id}</a>
        <div class="text-xs text-stone-400" title={t.invoices.createdBy}>{i.creatorName}</div>
      </td>
      <td class="max-w-72">
        <div class="truncate font-medium text-ink" title={i.invoice.description}>{i.projectName}</div>
        <div class="truncate text-xs text-stone-500" title={i.invoice.description}>{i.customerName}{i.invoice.description ? ` · ${i.invoice.description}` : ''}</div>
      </td>
      <td class="whitespace-nowrap tabular-nums">
        <div class="text-stone-700">{formatDate(i.invoice.date)}</div>
        <div class="text-xs text-stone-400" title={t.invoices.revenueMonth}>{formatDateMonth(i.invoice.revenueMonth)}</div>
      </td>
      <td class="whitespace-nowrap tabular-nums {overdueInvoice ? 'font-medium text-danger-600' : 'text-stone-700'}">{formatDate(i.invoice.dueDate)}</td>
      <td class="num text-ink">{formatAmount(totalAmount(i))}</td>
      <td class="num">
        <div class={remainingAmount(i) > 0 ? 'text-ink' : 'text-stone-400'}>{formatAmount(remainingAmount(i))}</div>
        {#if paidAmount(i) > 0 && remainingAmount(i) > 0}
          <div class="text-xs text-stone-400" title={t.invoices.paidAmount}>{t.invoices.paid} {formatAmount(paidAmount(i))}</div>
        {/if}
      </td>
      <td class="whitespace-nowrap">
        {#if overdueInvoice}
          <Badge tone="danger" label={t.invoices.overdue}/>
        {:else}
          <Badge tone={statusTones[i.invoice.status]} label={statusLabels[i.invoice.status]}/>
        {/if}
      </td>
      <td class="w-px whitespace-nowrap">
        <div class="flex items-center justify-end gap-1">
          {#if i.invoice.status === InvoiceStatus.CREATED}
            <Button size="sm" icon="send" title={t.invoices.markSent} onclick={() => setStatus(i, InvoiceStatus.SENT)}><span class="hidden 2xl:inline">{t.invoices.markSent}</span></Button>
          {:else if i.invoice.status === InvoiceStatus.SENT}
            <Button size="sm" icon="check" title={t.invoices.markPaid} onclick={() => setStatus(i, InvoiceStatus.PAID)}><span class="hidden 2xl:inline">{t.invoices.markPaid}</span></Button>
          {/if}
          <a class="btn ghost sm icon-only" href="/invoices/{i.invoice.id}" target="_blank" title={t.invoices.preview} aria-label={t.invoices.preview}>
            <Icon name="eye"/>
          </a>
          <Dropdown title={t.general.more} triggerClass="btn ghost sm icon-only">
            <Icon name="ellipsis"/>
            <svelte:fragment slot="open">
              {#if !$debi?.enabled}
                <button class="menu-item" onclick={() => invoiceToEdit = structuredClone(i.invoice)}><Icon name="pencil"/>{t.general.edit}</button>
              {/if}
              {#if i.invoice.status !== InvoiceStatus.PAID}
                <button class="menu-item" onclick={() => openPayment(i)}><Icon name="credit-card"/>{t.invoices.registerPayment}</button>
              {/if}
              <div class="my-1 border-t border-stone-100"></div>
              <button class="menu-item danger" disabled={i.invoice.status === InvoiceStatus.PAID} onclick={() => del(i.invoice.id)}><Icon name="trash"/>{t.general.delete}</button>
            </svelte:fragment>
          </Dropdown>
        </div>
      </td>
    </tr>
  </SortableTable>
</MainPageLayout>

<Modal title={t.invoices.edit} bind:show={invoiceToEdit} wide>
  {#if invoiceToEdit}
    <InvoiceForm invoice={invoiceToEdit} onSaved={onInvoiceSaved}/>
  {/if}
</Modal>

<Modal title={t.invoices.registerPayment} bind:show={invoiceToPay}>
  {#if invoiceToPay}
    <Form submit={savePayment} class="flex flex-col gap-5">
      <dl class="divide-y divide-stone-100 rounded-lg border border-stone-200 text-sm">
        {#each [[t.invoices.amountWithVat, totalAmount(invoiceToPay)], [t.invoices.paidAmount, paidAmount(invoiceToPay)], [t.invoices.remainingAmount, remainingAmount(invoiceToPay)]] as [label, value]}
          <div class="flex justify-between px-4 py-2.5">
            <dt class="text-stone-500">{label}</dt>
            <dd class="tabular-nums font-medium text-ink">{formatAmount(+value)}</dd>
          </div>
        {/each}
      </dl>
      <NumberField bind:value={paymentAmount} label={t.invoices.receivedAmount} helpText={t.invoices.paymentHelp}
                   unit="€" min={0} max={totalAmount(invoiceToPay)} step="0.01" autofocus/>
      <div class="form-actions">
        <Button class="primary" label={t.invoices.save} type="submit"/>
      </div>
    </Form>
  {/if}
</Modal>

<BreakdownModal invoices={breakdownInvoices} bind:show={breakdown}/>
