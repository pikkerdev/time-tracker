<script lang="ts">
  import {t} from 'i18n'
  import Form from 'src/forms/Form.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import SelectField from 'src/forms/SelectField.svelte'
  import Button from 'src/components/Button.svelte'
  import {
    type Id,
    type Project,
    type ProjectMemberRequest,
    ProjectMemberRole,
    type ProjectMemberUser
  } from 'src/api/types'
  import api from 'src/api/api'
  import {showToast} from 'src/stores/toasts'

  export let projectId: Id<Project>
  export let member = {} as ProjectMemberRequest
  export let onSaved: (member: ProjectMemberUser) => void

  const roleOptions = Object.fromEntries(Object.values(ProjectMemberRole).map(r => [r, t.members.roles[r]]))

  async function submit() {
    onSaved(await api.post<ProjectMemberUser>(`projects/${projectId}/members`, member))
    showToast(t.general.saved)
  }
</script>

<Form {submit} class="flex flex-col gap-4">
  <FormField label={t.users.email} bind:value={member.email} type="email" autofocus/>
  <div class="grid grid-cols-2 gap-3">
    <FormField label={t.users.firstName} required={false} bind:value={member.firstName}/>
    <FormField label={t.users.lastName} required={false} bind:value={member.lastName}/>
  </div>
  <SelectField label={t.users.role} bind:value={member.role} options={roleOptions}/>
  <div class="form-actions">
    <Button type="submit" class="primary" label={t.general.save}/>
  </div>
</Form>
