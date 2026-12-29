<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import SortableTable from 'src/components/SortableTable.svelte'
  import {t} from 'i18n'
  import {onMount} from 'svelte'
  import api from 'src/api/api'
  import {AuthRole, type User} from 'src/api/types'
  import Button from 'src/components/Button.svelte'
  import Badge from 'src/components/Badge.svelte'
  import Modal from 'src/components/Modal.svelte'
  import UserForm from 'src/pages/users/UserForm.svelte'
  import DebiSettingsButton from 'src/pages/users/DebiSettingsButton.svelte'
  import McpSettingsButton from 'src/pages/users/McpSettingsButton.svelte'
  import UserAvatar from 'src/layout/UserAvatar.svelte'

  const roleTones = {[AuthRole.ADMIN]: 'warning', [AuthRole.INTERNAL]: 'info', [AuthRole.EXTERNAL]: 'neutral', [AuthRole.CUSTOMER]: 'neutral'} as const

  let users: User[]
  let edit: User|false = false

  onMount(async () => users = await api.get('users'))

  function onSaved(user: User) {
    users = users.replaceById(user)
    edit = false
  }
</script>

<MainPageLayout title={t.users.title}>
  <svelte:fragment slot="after-title">
    <DebiSettingsButton/>
    <McpSettingsButton/>
  </svelte:fragment>
  <SortableTable columns={[
    [t.users.name, 'name'],
    [t.users.phone, 'phone'],
    [t.users.role, u => u.authRole],
    ''
  ]} items={users} let:item>
    <tr>
      <td>
        <div class="flex items-center gap-3">
          <UserAvatar user={item}/>
          <div class="min-w-0 leading-tight">
            <div class="truncate font-medium text-ink">{item.name}</div>
            <div class="truncate text-xs text-stone-500">{item.email}</div>
          </div>
        </div>
      </td>
      <td class="tabular-nums text-stone-600">{item.phone ?? ''}</td>
      <td><Badge tone={roleTones[item.authRole]} label={item.authRole.toTitleCase()}/></td>
      <td class="w-px">
        <Button class="ghost" size="sm" icon="pencil" title={t.general.edit} onclick={() => edit = structuredClone(item)}/>
      </td>
    </tr>
  </SortableTable>
</MainPageLayout>

<Modal title={edit ? edit.name : t.users.user} bind:show={edit}>
  {#if edit}
    <UserForm user={edit} {onSaved}/>
  {/if}
</Modal>
