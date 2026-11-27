<script lang="ts">
  import {t} from 'i18n'
  import type {Customer} from 'src/api/types'
  import api from 'src/api/api'
  import {showToast} from 'src/stores/toasts'
  import Button from 'src/components/Button.svelte'
  import Form from 'src/forms/Form.svelte'
  import FormField from 'src/forms/FormField.svelte'

  export let customer = {} as Customer
  export let onSaved: (customer: Customer) => void = () => {}

  async function submit() {
    customer = await api.post('customers', customer)
    showToast(t.general.saved)
    onSaved(customer)
  }
</script>

<Form {submit} class="grid gap-4 sm:grid-cols-2">
  <FormField class="sm:col-span-2" label={t.customers.name} bind:value={customer.name} autofocus/>
  <FormField class="sm:col-span-2" required={false} label={t.customers.legalName} bind:value={customer.legalName}/>
  <FormField required={false} label={t.customers.businessRegistryCode} bind:value={customer.businessRegistryCode}/>
  <FormField required={false} label={t.customers.vatId} bind:value={customer.vatId}/>
  <FormField required={false} type="email" label={t.customers.invoiceEmail} bind:value={customer.invoiceEmail}/>
  <FormField required={false} type="tel" label={t.customers.phone} bind:value={customer.phone}/>
  <FormField class="sm:col-span-2" required={false} label={t.customers.legalAddress} bind:value={customer.legalAddress}/>
  <div class="form-actions sm:col-span-2">
    <Button type="submit" label={t.general.save} class="primary"/>
  </div>
</Form>
