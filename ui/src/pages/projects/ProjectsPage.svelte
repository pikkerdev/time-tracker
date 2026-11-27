<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import ProjectFormModal from 'src/pages/projects/ProjectFormModal.svelte'
  import type {Customer, Id, Project} from 'src/api/types'
  import api from 'src/api/api'
  import {t} from 'i18n'
  import {Link} from '@keksworks/svelte-tiny-router'
  import {user} from 'src/stores/auth'
  import CheckboxField from 'src/forms/CheckboxField.svelte'
  import SegmentedControl from 'src/components/SegmentedControl.svelte'
  import Spinner from 'src/components/Spinner.svelte'
  import ProjectCard from 'src/pages/projects/ProjectCard.svelte'

  const SHOW_MY_PROJECTS_KEY = 'showMyProjects'

  export let customerId: Id<Customer>

  let projects: Project[] | undefined
  let scope = localStorage.getItem(SHOW_MY_PROJECTS_KEY) === 'true' ? 'my' : 'all'
  let showDeleted = false

  async function load(customerId?: Id<Customer>, myProjects?: boolean, includeDeleted?: boolean) {
    const params = new URLSearchParams()
    if (myProjects) params.append('myProjects', 'true')
    if (includeDeleted) params.append('includeDeleted', 'true')
    projects = await api.get(customerId ? `customers/${customerId}/projects` : `projects?${params}`)
  }

  $: localStorage.setItem(SHOW_MY_PROJECTS_KEY, String(scope == 'my'))
  $: load(customerId, scope == 'my', showDeleted)
  $: customerName = customerId && projects?.[0]?.customerName
</script>

<MainPageLayout title={customerName || t.projects.title}>
  <svelte:fragment slot="breadcrumb">
    {#if customerId}
      <Link to="/customers" class="mb-1 inline-block text-[13px] text-stone-500 hover:text-ink">{t.customers.title}</Link>
    {/if}
  </svelte:fragment>
  <svelte:fragment slot="after-title">
    {#if $user.isAdmin}
      <ProjectFormModal class="primary" icon="plus" project={customerId ? {customerId} as Project : undefined}/>
    {/if}
  </svelte:fragment>

  <svelte:fragment slot="toolbar">
    {#if !customerId && ($user.isAdmin || $user.isInternal)}
      <SegmentedControl bind:value={scope} label={t.projects.title} options={{my: t.projects.myProjects, all: t.projects.all}}/>
      {#if $user.isAdmin}
        <CheckboxField class="ml-2" label={t.projects.showDeleted} bind:checked={showDeleted}/>
      {/if}
    {/if}
  </svelte:fragment>

  {#if !projects}
    <Spinner/>
  {:else if !projects.length}
    <div class="rounded-lg border border-dashed border-stone-300 py-16 text-center text-sm text-stone-400">{t.projects.noProjects}</div>
  {:else}
    <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 2xl:grid-cols-4">
      {#each projects as project (project.id)}
        <ProjectCard {project}/>
      {/each}
    </div>
  {/if}
</MainPageLayout>
