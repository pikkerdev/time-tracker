<script lang="ts">
  import {type InvoiceRow, InvoiceRowType} from 'src/api/types'
  import FormField from 'src/forms/FormField.svelte'
  import {formatAmount, t} from 'i18n'
  import Button from 'src/components/Button.svelte'

  export let rows: InvoiceRow[] = []
  export let label: string|undefined = undefined

  function addRow() {
    rows = [...rows, {description: '', hours: undefined, rate: undefined, amount: 0, type: InvoiceRowType.CUSTOM}]
  }

  function removeRow(index: number) {
    rows = rows.filter((_, i) => i !== index)
  }

  function updateAmount(index: number) {
    const row = rows[index]
    if (row.hours !== undefined && row.rate !== undefined) row.amount = Number((row.hours * row.rate).toFixed(2))
    rows = rows
  }

  $: total = rows.sum(r => +r.amount || 0)
</script>

<div class="invoice-rows">
  {#if label}<div class="field-label">{label}</div>{/if}
  {#if rows.length}
    <div class="overflow-hidden rounded-lg border border-stone-200">
      <div class="hidden grid-cols-[minmax(0,1fr)_5.5rem_6.5rem_7.5rem_4rem_2rem] gap-2 border-b border-stone-200 bg-stone-50 px-3 py-2 text-xs font-medium text-stone-500 sm:grid">
        <span>{t.invoices.itemDescription}</span>
        <span class="text-right">{t.invoices.hours}</span>
        <span class="text-right">{t.invoices.rate}</span>
        <span class="text-right">{t.invoices.amount}</span>
        <span class="text-center">{t.invoices.lateFee}</span>
        <span></span>
      </div>
      <div class="divide-y divide-stone-100">
        {#each rows as row, i (i)}
          {@const locked = row.type === InvoiceRowType.TIMEENTRY}
          <div class="grid grid-cols-[minmax(0,1fr)_2rem] gap-2 px-3 py-2 sm:grid-cols-[minmax(0,1fr)_5.5rem_6.5rem_7.5rem_4rem_2rem]">
            <FormField title={t.invoices.itemDescription} bind:value={row.description} disabled={locked}/>
            <div class="col-span-2 grid grid-cols-3 gap-2 max-sm:order-last sm:contents">
              <FormField title={t.invoices.hours} placeholder={t.invoices.hours} class="[&_input]:text-right" type="number" step="0.01" bind:value={row.hours} oninput={() => updateAmount(i)} required={!!row.rate} disabled={locked}/>
              <FormField title={t.invoices.rate} placeholder={t.invoices.rate} class="[&_input]:text-right" type="number" step="0.01" bind:value={row.rate} oninput={() => updateAmount(i)} required={!!row.hours} disabled={locked}/>
              <FormField title={t.invoices.amount} placeholder={t.invoices.amount} class="[&_input]:text-right" type="number" step="0.01" bind:value={row.amount} disabled={locked || !!row.rate || !!row.hours}/>
              <label class="flex items-center gap-2 text-sm sm:justify-center">
                <input type="checkbox" title={t.invoices.lateFee} checked={row.type === InvoiceRowType.LATE_FEE} onchange={e => row.type = e.currentTarget.checked ? InvoiceRowType.LATE_FEE : InvoiceRowType.CUSTOM} disabled={locked || row.type === InvoiceRowType.CORRECTION}>
                <span class="sm:hidden">{t.invoices.lateFee}</span>
              </label>
            </div>
            {#if !locked}
              <Button class="ghost danger-hover" size="sm" icon="trash" title={t.general.delete} onclick={() => removeRow(i)}/>
            {/if}
          </div>
        {/each}
      </div>
      <div class="flex justify-between border-t border-stone-200 bg-stone-50 px-3 py-2 text-sm">
        <span class="text-stone-500">{t.invoices.subtotal}</span>
        <span class="font-medium tabular-nums text-ink">{formatAmount(total)}</span>
      </div>
    </div>
  {/if}
  <Button class="ghost mt-2 -ml-2" size="sm" icon="plus" label={t.invoices.addRow} onclick={addRow}/>
</div>
