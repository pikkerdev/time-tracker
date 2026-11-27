<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import SortableTable from 'src/components/SortableTable.svelte'
  import api from 'src/api/api'
  import {type Customer, type Id, Status} from 'src/api/types'
  import {t} from 'i18n'
  import Button from 'src/components/Button.svelte'
  import {Link, navigate} from '@keksworks/svelte-tiny-router'
  import Modal from 'src/components/Modal.svelte'
  import CustomerForm from 'src/pages/customers/CustomerForm.svelte'
  import {showToast} from 'src/stores/toasts'
  import {user} from 'src/stores/auth'
  import CheckboxField from 'src/forms/CheckboxField.svelte'

  let customers: Customer[]
  let edit: Customer | false = false
  let deleted = false

  async function load(deleted: boolean) {
    customers = await api.get(`customers?isDeleted=${deleted}`)
  }

  async function setStatus(id: Id<Customer>, status: Status) {
    if (status == Status.ACTIVE || confirm(t.general.deleteConfirm)) {
      await api.post<Customer>(`customers/${id}`, `"${status}"`)
      showToast(status == Status.ACTIVE ? t.general.setActive : t.general.deleted)
      customers = customers.filter(c => c.id !== id)
    }
  }

  function onSaved(customer: Customer) {
    customers = customers.replaceById(customer)
    edit = false
  }

  $: load(deleted)
</script>

<MainPageLayout title={t.customers.title}>
  <svelte:fragment slot="after-title">
    {#if $user.isAdmin}
      <Button class="primary" icon="plus" label={t.customers.add} onclick={() => edit = {} as Customer}/>
    {/if}
  </svelte:fragment>
  <svelte:fragment slot="toolbar">
    <CheckboxField label={t.general.showDeleted} bind:checked={deleted}/>
  </svelte:fragment>

  <SortableTable columns={[
    [t.customers.name, 'name'],
    [t.customers.businessRegistryCode, 'businessRegistryCode'],
    [t.customers.vatId, 'vatId'],
    [t.customers.contact, 'invoiceEmail'],
    [t.customers.legalAddress, 'legalAddress'],
    ''
  ]} items={customers} let:item={c}>
    <tr>
      <td class="max-w-64">
        <Link to="/customers/{c.id}/projects" class="block truncate font-medium text-ink hover:underline hover:underline-offset-4">{c.name}</Link>
        {#if c.legalName && c.legalName != c.name}<div class="truncate text-xs text-stone-500">{c.legalName}</div>{/if}
      </td>
      <td class="tabular-nums text-stone-600">{c.businessRegistryCode ?? ''}</td>
      <td class="tabular-nums text-stone-600">{c.vatId ?? ''}</td>
      <td class="text-stone-600">
        {#if c.invoiceEmail}<a href="mailto:{c.invoiceEmail}" class="block hover:text-ink">{c.invoiceEmail}</a>{/if}
        {#if c.phone}<div class="text-xs text-stone-500 tabular-nums">{c.phone}</div>{/if}
      </td>
      <td class="max-w-64 text-stone-600"><div class="truncate" title={c.legalAddress}>{c.legalAddress ?? ''}</div></td>
      <td class="w-px whitespace-nowrap">
        <div class="flex items-center justify-end gap-0.5">
          <Button class="ghost" size="sm" label={t.projects.title} onclick={() => navigate(`/customers/${c.id}/projects`)}/>
          {#if $user.isAdmin}
            {#if c.status == Status.ACTIVE}
              <Button class="ghost" size="sm" icon="pencil" title={t.general.edit} onclick={() => edit = structuredClone(c)}/>
              <Button class="ghost danger-hover" size="sm" icon="trash" title={t.general.delete} onclick={() => setStatus(c.id, Status.DELETED)}/>
            {:else}
              <Button class="ghost" size="sm" icon="rotate-ccw" label={t.general.setActive} onclick={() => setStatus(c.id, Status.ACTIVE)}/>
            {/if}
          {/if}
        </div>
      </td>
    </tr>
  </SortableTable>
</MainPageLayout>

<Modal title={edit && edit.id ? t.customers.edit : t.customers.add} bind:show={edit}>
  {#if edit}
    <CustomerForm customer={edit} {onSaved}/>
  {/if}
</Modal>
