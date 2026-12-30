<script lang="ts">
  import {showToast, ToastType} from 'src/stores/toasts'
  import api from 'src/api/api'
  import {replaceValues, t, today, toISODate} from 'i18n'
  import type {Invoice, InvoiceCreateRequest, InvoiceUpdateRequest} from 'src/api/types'
  import Button from 'src/components/Button.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import Form from 'src/forms/Form.svelte'
  import Icon from 'src/icons/Icon.svelte'
  import {debi, debiInvoicesUrl, showDebiResult} from 'src/stores/debi'
  import {navigate} from '@keksworks/svelte-tiny-router'
  import InvoiceRowField from 'src/pages/invoices/invoice/InvoiceRowField.svelte'
  import MonthSelectField from 'src/forms/MonthSelectField.svelte'
  import CheckboxField from 'src/forms/CheckboxField.svelte'

  export let selectedEntryIds: string[] = []
  export let show = true
  export let invoice: Invoice | undefined = undefined
  export let onSaved: (invoice: Invoice) => void = () => {}

  let req = invoice ? {...invoice} as InvoiceUpdateRequest : {
    date: today,
    dueDate: toISODate(today, d => { d.setDate(d.getDate() + 14) }),
    revenueMonth: toISODate(today, d => { d.setDate(1) }),
    timeEntryIds: selectedEntryIds,
    rows: [],
    title: '',
    description: '',
    fixedPrice: false
  } as InvoiceCreateRequest

  let fixedPrice = false
  let created: Invoice | undefined

  $: isEdit = !!invoice
  $: inDebi = !isEdit && $debi?.enabled

  async function submit() {
    if (req.dueDate < req.date) {
      showToast(t.invoices.dueDateBeforeDate, {type: ToastType.ERROR})
      return
    }
    if (!invoice && !inDebi && fixedPrice && !(req.rows ?? []).some(row => row.amount > 0)) {
      showToast(t.invoices.fixedPriceAmountRequired, {type: ToastType.ERROR})
      return
    }
    if (invoice) {
      const body = {
        id: invoice.id,
        date: req.date,
        title: req.title.replaceAll(' ', '_'),
        description: req.description,
        dueDate: req.dueDate,
        revenueMonth: req.revenueMonth,
        rows: req.rows
      }
      const saved = await api.post<Invoice>(`invoices/${invoice.id}`, body)
      show = false
      onSaved(saved)
    } else {
      const saved = await api.post<Invoice>('invoices', {...req, fixedPrice, title: req.title.replaceAll(' ', '_')})
      onSaved(saved)
      if (saved.debiId) {
        created = saved
        return
      }
      show = false
      if (saved.debiState) return showDebiResult(saved)
      navigate('/invoices')
    }
    showToast(t.general.saved)
  }
</script>

{#if created?.debiId && $debi}
  <p class="mb-5 text-sm text-stone-600">{replaceValues(t.debi.created, {number: created.debiNumber})}</p>
  <div class="form-actions">
    <Button label={t.general.close} onclick={() => show = false}/>
    <a class="btn primary" href={debiInvoicesUrl($debi, created.debiId)} target="_blank" onclick={() => show = false}><Icon name="external-link"/>{t.debi.openInvoice}</a>
  </div>
{:else}
  <Form {submit} class="flex flex-col gap-4">
    <div class="grid gap-4 sm:grid-cols-2">
      {#if !inDebi}<FormField bind:value={req.title} label={t.invoices.invoiceTitle} autofocus/>{/if}
      <FormField bind:value={req.description} label={t.invoices.description} required={!inDebi} class={inDebi ? 'sm:col-span-2' : ''}/>
    </div>
    <div class="grid gap-4 sm:grid-cols-3">
      <FormField bind:value={req.date} label={t.invoices.date} type="date"/>
      <FormField bind:value={req.dueDate} label={t.invoices.dueDate} type="date" min={req.date}/>
      <MonthSelectField bind:from={req.revenueMonth} to={undefined} label={t.invoices.revenueMonth}/>
    </div>
    {#if !isEdit}
      <div class="rounded-lg border border-stone-200 bg-stone-50 px-4 py-3">
        <CheckboxField label={t.invoices.fixedPrice} bind:checked={fixedPrice}/>
        {#if fixedPrice}
          <p class="mt-1.5 pl-6 text-[13px] text-stone-500">{inDebi ? t.debi.fixedPriceHelp : t.invoices.fixedPriceHelp}</p>
        {/if}
      </div>
    {/if}
    {#if !inDebi}<InvoiceRowField bind:rows={req.rows} label={t.invoices.customRows}/>{/if}
    <div class="form-actions">
      <Button class="primary" label={isEdit ? t.invoices.save : inDebi ? t.debi.create : t.invoices.create} type="submit"/>
    </div>
  </Form>
{/if}
