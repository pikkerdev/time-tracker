<script lang="ts">
  import {type Project, Status} from 'src/api/types'
  import {formatAmount, t} from 'i18n'
  import {Link} from '@keksworks/svelte-tiny-router'
  import Badge from 'src/components/Badge.svelte'
  import {isOverBudget} from 'src/pages/projects/context'

  export let project: Project

  $: overBudget = isOverBudget(project)
  $: used = project.budget > 0 ? Math.min(100, project.spent / project.budget * 100) : 0
</script>

<Link to="/projects/{project.id}" class="project-card group flex flex-col rounded-lg border border-stone-200 bg-white p-4 transition hover:border-stone-300 hover:shadow-sm hover:shadow-stone-900/5">
  <div class="flex h-5 items-center gap-2">
    <span class="size-2 shrink-0 rounded-full" style="background-color: {project.color}"></span>
    <span class="truncate text-xs text-stone-500">{project.customerName}</span>
    <span class="ml-auto flex gap-1">
      {#if project.status == Status.DELETED}<Badge label={t.general.deleted}/>{/if}
      {#if overBudget}<Badge tone="danger" label={t.projects.overBudget}/>{/if}
    </span>
  </div>
  <h3 class="mt-2 text-[15px] leading-snug group-hover:underline group-hover:decoration-stone-300 group-hover:underline-offset-4">{project.name}</h3>
  {#if project.description}
    <p class="mt-1 line-clamp-2 text-[13px] text-stone-500">{project.description}</p>
  {/if}
  {#if project.budget > 0}
    <div class="mt-auto pt-4">
      <div class="h-1 overflow-hidden rounded-full bg-stone-100">
        <div class="h-full rounded-full {overBudget ? 'bg-danger-500' : 'bg-ink'}" style="width: {used}%"></div>
      </div>
      <div class="mt-1.5 flex justify-between text-xs tabular-nums text-stone-500">
        <span>{formatAmount(project.spent, project.currency)}</span>
        <span>{formatAmount(project.budget, project.currency)}</span>
      </div>
    </div>
  {/if}
</Link>
