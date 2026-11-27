<script lang="ts">
  import Modal from 'src/components/Modal.svelte'
  import {t} from 'i18n'
  import Button from 'src/components/Button.svelte'
  import type {Members} from 'src/pages/projects/context'
  import SelectField from 'src/forms/SelectField.svelte'
  import UserAvatar from 'src/layout/UserAvatar.svelte'
  import {
    AuthRole,
    type Id,
    type Project,
    type ProjectMember,
    type ProjectMemberRequest,
    ProjectMemberRole,
    type ProjectMemberUser,
    type User
  } from 'src/api/types'
  import api from 'src/api/api'
  import {showToast} from 'src/stores/toasts'
  import Form from 'src/forms/Form.svelte'
  import ProjectMemberForm from 'src/pages/projects/project/ProjectMemberForm.svelte'

  export let members: Members
  export let projectId: Id<Project>

  let users: User[] = []
  let show = false
  let email: `${string}@${string}`
  let role: ProjectMemberRole
  let userRole: AuthRole | undefined = undefined
  let addMember = false
  const roleOptions = Object.fromEntries(Object.values(ProjectMemberRole).filter(e => e !== ProjectMemberRole.CUSTOMER).map(e => [e, t.members.roles[e]]))

  async function onclick() {
    show = true
    users = await api.get('users')
  }

  async function submit() {
    userRole = undefined
    return save({email, role})
  }

  async function changeMemberRole(m: ProjectMemberUser) {
    return save({email: m.user.email, role: m.member.role})
  }

  async function save(req: Partial<ProjectMemberRequest>) {
    const member = await api.post<ProjectMemberUser>(`projects/${projectId}/members`, req)
    members[member.user.id] = member
    showToast(t.general.saved)
  }

  async function deleteMember(memberId: Id<ProjectMember>) {
    if (!confirm(t.general.deleteConfirm)) return
    await api.delete(`projects/member/${memberId}`)
    members = Object.fromEntries(Object.entries(members).filter(([, m]) => m.member.id !== memberId))
    showToast(t.general.deleted)
  }

  function onSaved(member: ProjectMemberUser) {
    members[member.user.id] = member
    addMember = false
  }

  $: if (email) userRole = users.find(u => u.email === email)?.authRole
</script>

<Button label={t.members.title} icon="users" {onclick}/>

<Modal bind:show title={t.members.title} wide>
  <ul class="-mx-6 divide-y divide-stone-100 border-y border-stone-100">
    {#each Object.values(members ?? {}) as m (m.member.id)}
      <li class="flex items-center gap-3 px-6 py-2.5">
        <UserAvatar user={m.user}/>
        <div class="min-w-0 flex-1 leading-tight">
          <div class="truncate text-sm font-medium text-ink">{m.user.name}</div>
          <div class="truncate text-xs text-stone-500">{m.user.email}</div>
        </div>
        {#if m.user.isCustomer}
          <span class="text-sm text-stone-500">{t.members.roles[m.member.role]}</span>
        {:else}
          <SelectField class="w-36" title={t.users.role} bind:value={m.member.role} options={roleOptions} onchange={() => changeMemberRole(m)}/>
        {/if}
        <Button class="ghost danger-hover" size="sm" icon="trash" title={t.members.deleteMember} onclick={() => deleteMember(m.member.id)}/>
      </li>
    {:else}
      <li class="px-6 py-8 text-center text-sm text-stone-400">{t.general.noItems}</li>
    {/each}
  </ul>

  <h3 class="mt-6 mb-3">{t.members.addMember}</h3>
  <Form {submit} class="flex flex-wrap items-start gap-2">
    <SelectField class="min-w-56 flex-1" bind:value={email} placeholder={t.members.chooseMember}
                 options={users.filter(u => !members?.[u.id]).indexBy(u => u.email, u => `${u.name} (${u.email})`)}/>
    {#if !(userRole == AuthRole.CUSTOMER || userRole == undefined)}
      <SelectField class="w-40" bind:value={role} placeholder={t.members.chooseRole} options={roleOptions}/>
    {/if}
    <Button type="submit" class="primary" icon="plus" label={t.general.add}/>
  </Form>
  <Button class="link mt-4 text-[13px]! text-stone-500! hover:text-ink!" label="{t.members.newMember} →" onclick={() => addMember = true}/>
</Modal>

<Modal title={t.members.newMember} bind:show={addMember}>
  <ProjectMemberForm {projectId} {onSaved}/>
</Modal>
