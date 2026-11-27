<script lang="ts">
  import {type Customer, type Project, ProjectMemberRole} from 'src/api/types'
  import Modal from 'src/components/Modal.svelte'
  import {formatCurrency, t} from 'i18n'
  import Button from 'src/components/Button.svelte'
  import Form from 'src/forms/Form.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import TextAreaField from 'src/forms/TextAreaField.svelte'
  import api from 'src/api/api'
  import {showToast} from 'src/stores/toasts'
  import SelectField from 'src/forms/SelectField.svelte'
  import {navigate} from '@keksworks/svelte-tiny-router'
  import NumberField from 'src/forms/NumberField.svelte'
  import ColorField from 'src/forms/ColorField.svelte'

  export let project = {} as Project
  export let label = t.projects.new
  export let icon = ''

  const isNew = !project.id
  const billedRoles = Object.values(ProjectMemberRole).filter(r => r !== ProjectMemberRole.CUSTOMER)
  let customers = [] as Customer[]
  let show = false
  let form = {} as Project

  async function submit() {
    project = await api.post('projects' + (isNew ? '' : '/' + project.id), form) as Project
    project.customerName = customers.find(c => c.id === project.customerId)?.name
    showToast(t.general.saved)
    show = false
    if (isNew) navigate(`/projects/${project.id}`)
  }

  async function onclick() {
    form = structuredClone({...project, hourlyRates: project.hourlyRates ?? {}, color: project.color ?? '#1c1e2b'})
    show = true
    customers = await api.get('customers')
  }
</script>

<Button {label} {icon} {onclick} class={$$props.class ?? 'default'}/>

<Modal bind:show title={label}>
  <Form {submit} class="flex flex-col gap-4">
    <SelectField label={t.customers.customer} bind:value={form.customerId} options={customers.map(c => [c.id, c.name]).toObject()} emptyOption=""/>
    <FormField label={t.projects.name} bind:value={form.name}/>
    <TextAreaField label={t.projects.description} bind:value={form.description} rows={3} required={false}/>
    <fieldset>
      <legend class="field-label">{t.projects.hourlyRates}</legend>
      <div class="grid grid-cols-3 gap-3">
        {#each billedRoles as role}
          <NumberField label={t.members.roles[role]} class="[&_label]:font-normal [&_label]:text-stone-500" bind:value={form.hourlyRates[role]} unit={formatCurrency(form.currency)} step="0.01"/>
        {/each}
      </div>
    </fieldset>
    <div class="grid grid-cols-2 gap-3">
      <NumberField label={t.projects.budget} bind:value={form.budget} unit={formatCurrency(form.currency)} step="0.01"/>
      <ColorField label={t.projects.color} bind:value={form.color}/>
    </div>
    <FormField label={t.projects.storyTrackerId} bind:value={form.storyTrackerId} required={false}/>
    <div class="form-actions">
      <Button label={t.general.cancel} onclick={() => show = false}/>
      <Button type="submit" label={t.general.save} class="primary"/>
    </div>
  </Form>
</Modal>
