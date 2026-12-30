<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import {type Id, type Project, ProjectMemberRole, type ProjectMemberUser, Status} from 'src/api/types'
  import {onMount} from 'svelte'
  import api from 'src/api/api'
  import {formatAmount, formatHours, t} from 'i18n'
  import ProjectFormModal from 'src/pages/projects/ProjectFormModal.svelte'
  import {isOverBudget, type ProjectContext, projectTotals} from 'src/pages/projects/context'
  import ProjectMembersModal from 'src/pages/projects/project/ProjectMembersModal.svelte'
  import {user} from 'src/stores/auth'
  import Button from 'src/components/Button.svelte'
  import Badge from 'src/components/Badge.svelte'
  import Stat from 'src/components/Stat.svelte'
  import Spinner from 'src/components/Spinner.svelte'
  import UserAvatar from 'src/layout/UserAvatar.svelte'
  import {showToast} from 'src/stores/toasts'
  import {Link, navigate} from '@keksworks/svelte-tiny-router'
  import Icon from 'src/icons/Icon.svelte'
  import ProjectBarChart from 'src/pages/projects/project/ProjectBarChart.svelte'

  export let id: Id<Project>

  let ctx: ProjectContext | undefined

  $: project = ctx?.project
  $: totals = projectTotals(ctx?.stats ?? {})
  $: budgetRemaining = (project?.budget ?? 0) - (project?.spent ?? 0)
  $: money = (amount: number) => formatAmount(amount, project?.currency)

  onMount(async () => {
    ctx = await api.get('projects/' + id)
    api.get<ProjectMemberUser[]>(`projects/${id}/members`).then(r => {
      ctx!.members = r.indexBy(m => m.user.id)
    })
  })

  async function deleteProject() {
    if (confirm(t.general.deleteConfirm)) {
      await api.delete(`projects/${id}`)
      navigate(`/projects`)
      showToast(`${t.general.deleted}: ${project?.name}`)
    }
  }
</script>

<MainPageLayout title={project?.name}>
  <svelte:fragment slot="breadcrumb">
    <div class="mb-1 flex items-center gap-1.5 text-[13px] text-stone-500">
      <Link to="/projects" class="hover:text-ink">{t.projects.title}</Link>
      {#if project}
        <Icon name="chevron-right" class="size-3 text-stone-300"/>
        <Link to="/customers/{project.customerId}/projects" class="hover:text-ink">{project.customerName}</Link>
      {/if}
    </div>
  </svelte:fragment>
  <svelte:fragment slot="after-title">
    {#if ctx && $user.isAdmin}
      <ProjectMembersModal bind:members={ctx.members} projectId={ctx.project.id}/>
      <ProjectFormModal bind:project={ctx.project} label={t.projects.edit} icon="pencil"/>
      <Button icon="trash" class="danger" title={t.general.delete} onclick={deleteProject}/>
    {/if}
  </svelte:fragment>

  {#if !ctx || !project}
    <Spinner/>
  {:else}
    <div class="-mt-3 mb-6 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-stone-500">
      <span class="flex items-center gap-1.5"><span class="size-2.5 rounded-full" style="background-color: {project.color}"></span>{project.currency}</span>
      {#if project.status === Status.DELETED}<Badge label={t.general.deleted}/>{/if}
      {#if isOverBudget(project)}<Badge tone="danger" label={t.projects.overBudget}/>{/if}
      {#if project.storyTrackerId}
        <a class="flex items-center gap-1.5 hover:text-ink" href="https://story.pikker.dev/projects/{project.storyTrackerId}" target="_blank">
          <Icon name="storytracker" class="size-3.5"/>{project.storyTrackerId}<Icon name="external-link" class="size-3 text-stone-400"/>
        </a>
      {/if}
    </div>
    {#if project.description}
      <p class="-mt-2 mb-6 max-w-3xl text-[15px] whitespace-pre-line text-stone-600">{project.description}</p>
    {/if}

    <div class="stats grid-cols-2 md:grid-cols-3">
      <Stat label={t.projects.totalHours} value={formatHours(totals.totalHours)} hint="{t.projects.unbilledHours}: {formatHours(totals.unbilledHours)}"/>
      <Stat label={t.projects.workValue} value={money(totals.workValue)}/>
      <Stat label={t.projects.unbilledWorkValue} value={money(totals.unbilledWorkValue)}/>
      <Stat label={t.projects.revenue} value={money(totals.revenue)} hint="{t.projects.profit}: {money(totals.profit)}"/>
      {#if $user.isAdmin}<Stat label={t.invoices.unpaid} value={money(totals.unpaidRevenue)}/>{/if}
      <Stat label={t.projects.budgetRemaining} value={project.budget ? money(budgetRemaining) : '–'} tone={isOverBudget(project) ? 'danger' : ''}
            hint={project.budget ? `${t.projects.budget}: ${money(project.budget)}` : ''}>
        {#if project.budget}
          <div class="mt-1 h-1 overflow-hidden rounded-full bg-stone-100">
            <div class="h-full rounded-full {isOverBudget(project) ? 'bg-danger-500' : 'bg-ink'}" style="width: {Math.min(100, project.spent / project.budget * 100)}%"></div>
          </div>
        {/if}
      </Stat>
    </div>

    <div class="mt-6 grid grid-cols-1 items-start gap-6 lg:grid-cols-[minmax(0,1fr)_18rem]">
      <section class="card p-5">
        <ProjectBarChart label={t.projects.monthlyHoursAndRevenue} data={ctx.stats} currency={project.currency}/>
      </section>

      <aside class="card divide-y divide-stone-100">
        <section class="p-5">
          <h3 class="mb-3">{t.projects.hourlyRates}</h3>
          <dl class="space-y-1.5 text-sm">
            {#each Object.values(ProjectMemberRole) as role}
              {@const rate = project.hourlyRates[role]}
              {#if rate}
                <div class="flex justify-between gap-4">
                  <dt class="text-stone-500">{t.members.roles[role]}</dt>
                  <dd class="tabular-nums text-ink">{money(rate)}</dd>
                </div>
              {/if}
            {/each}
          </dl>
        </section>
        {#if ctx.members}
          <section class="p-5">
            <h3 class="mb-3">{t.members.title}</h3>
            <ul class="space-y-2.5">
              {#each Object.values(ctx.members) as m (m.member.id)}
                <li class="flex items-center gap-2.5 text-sm">
                  <UserAvatar user={m.user} class="size-6! text-[10px]!"/>
                  <span class="min-w-0 flex-1 truncate text-ink">{m.user.name}</span>
                  <span class="text-xs text-stone-500">{t.members.roles[m.member.role]}</span>
                </li>
              {/each}
            </ul>
          </section>
        {/if}
        {#if project.activities?.length}
          <section class="p-5">
            <h3 class="mb-3">{t.timeEntries.activities}</h3>
            <div class="flex flex-wrap gap-1.5">
              {#each project.activities as activity}
                <Badge label={activity}/>
              {/each}
            </div>
          </section>
        {/if}
      </aside>
    </div>
  {/if}
</MainPageLayout>
