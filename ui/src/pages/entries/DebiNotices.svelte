<script lang="ts">
  import {onMount} from 'svelte'
  import {formatDate, resolve, t} from 'i18n'
  import api from 'src/api/api'
  import {type Invoice, InvoiceDebiState, type InvoiceView} from 'src/api/types'
  import Button from 'src/components/Button.svelte'
  import {debiStateLabels} from 'src/pages/invoices/invoiceUtils'
  import {showDebiResult} from 'src/stores/debi'
  import {showToast} from 'src/stores/toasts'

  export let onChanged: () => void = () => {}

  let invoices: InvoiceView[] = []

  export async function load() {
    invoices = await api.get<InvoiceView[]>('debi/invoices')
  }

  onMount(load)

  async function reload() {
    await load()
    onChanged()
  }

  async function send(invoice: Invoice) {
    showDebiResult(await api.post<Invoice>(`debi/invoices/${invoice.id}/send`))
    await reload()
  }

  async function cancel(invoice: Invoice) {
    if (!confirm(t.debi.cancelConfirm)) return
    await api.delete(`debi/invoices/${invoice.id}`)
    showToast(t.debi.timesFreed)
    await reload()
  }

  async function resolveCredited(invoice: Invoice, billAgain: boolean) {
    await api.post(`debi/invoices/${invoice.id}/credited`, `${billAgain}`)
    showToast(billAgain ? t.debi.timesFreed : t.general.saved)
    await reload()
  }

  function message(invoice: Invoice) {
    if (invoice.debiState == InvoiceDebiState.REFUSED) return resolve(invoice.debiError!) ?? invoice.debiError
    return invoice.debiState == InvoiceDebiState.CREDITED ? t.debi.billAgainQuestion : t.debi.queuedHelp
  }
</script>

{#if invoices.length}
  <ul class="mb-4 divide-y divide-warning-200 rounded-lg bg-warning-50 text-sm ring-1 ring-warning-200 ring-inset">
    {#each invoices as {invoice, projectName, customerName} (invoice.id)}
      <li class="flex flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3">
        <div class="min-w-0 flex-1">
          <div class="font-medium text-ink">
            {debiStateLabels[invoice.debiState!]}: {customerName} · {projectName} · {invoice.debiNumber ? `#${invoice.debiNumber}` : formatDate(invoice.date)}
          </div>
          <div class="text-stone-600">{message(invoice)}</div>
        </div>
        <div class="flex gap-1.5">
          {#if invoice.debiState == InvoiceDebiState.CREDITED}
            <Button size="sm" label={t.debi.keepBilled} onclick={() => resolveCredited(invoice, false)}/>
            <Button size="sm" label={t.debi.billAgain} onclick={() => resolveCredited(invoice, true)}/>
          {:else}
            <Button size="sm" label={t.debi.cancelInvoice} onclick={() => cancel(invoice)}/>
            <Button size="sm" label={t.debi.sendAgain} onclick={() => send(invoice)}/>
          {/if}
        </div>
      </li>
    {/each}
  </ul>
{/if}
