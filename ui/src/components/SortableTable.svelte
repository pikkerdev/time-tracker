<script lang="ts">
  import {t} from 'i18n'
  import Spinner from 'src/components/Spinner.svelte'
  import Icon from 'src/icons/Icon.svelte'
  import {debounce} from 'src/shared/debounce'

  type Column = keyof T | '' | false | undefined
  type Field = Column | ((item: T) => any)
  type T = $$Generic

  export let id: string|undefined = undefined
  export let items: T[]|undefined
  export let columns: (Column | [string, Field])[]
  export let rightAlignFrom: keyof T | undefined = undefined
  export let rightAlign: (Column | string)[] = []
  export let sortedBy: Field = undefined, asc = 1
  export let renderMax = 100

  $: visibleItems = items?.slice(0, renderMax) ?? []
  $: fields = columns.map(c => c instanceof Array ? c[1] ?? c[0] : c) as Field[]
  $: columnLabels = columns.map(c => c instanceof Array ? c[0] : c) as (string|undefined)[]
  $: if (rightAlignFrom) rightAlign = columnLabels.slice(fields.indexOf(rightAlignFrom))
  $: rightAlignIndices = new Set(rightAlign.map(c => columnLabels.indexOf(c as string)))

  function get(item: T, by: Field) {
    const v = by instanceof Function ? by(item) : by && item[by]
    return v?.toLowerCase ? v.toLowerCase() : v ?? ''
  }

  function sortBy(array: T[], by: Field) {
    if (sortedBy === by) asc = -asc; else asc = 1
    sortedBy = by
    return array.sort((a, b) => {
      const bya = get(a, by), byb = get(b, by)
      if (bya === byb) return 0
      else if (bya > byb) return asc
      else return -asc
    })
  }

  function onScroll() {
    if (!items || renderMax >= items.length) return
    const scrollMax = document.body.scrollHeight - window.innerHeight
    if (window.scrollY == scrollMax) {
      renderMax = items.length
      setTimeout(() => scrollTo(0, document.body.scrollHeight))
    }
    else if (window.scrollY > scrollMax - window.innerHeight) renderMax += 50
  }
</script>

<svelte:window on:scroll={debounce(onScroll, 300)}/>

<div class="data-table overflow-x-auto rounded-lg border border-stone-200 bg-white {$$props.class ?? ''}">
  <table {id}>
    <thead>
    <tr>
      {#each columnLabels as column, i}
        {#if column || column === ''}
          <th onclick={() => items = items && !!column ? sortBy(items, fields[i]) : items}
              scope="col"
              class:text-right={rightAlignIndices.has(i)}
              class:sortable={!!column}
              class:sorted={sortedBy === fields[i]}>
            {#if column}
              <span class="inline-flex items-center gap-1">
                {column}
                <Icon name={sortedBy === fields[i] && asc === -1 ? 'chevron-up' : 'chevron-down'} class="sort-icon size-3"/>
              </span>
            {/if}
          </th>
        {/if}
      {/each}
    </tr>
    {#if items}
      <slot name="thead"/>
    {/if}
    </thead>
    <tbody>
    {#if items}
      {#if !items.length}
        <tr>
          <td colspan={columns.length} class="empty">{t.general.noItems}</td>
        </tr>
      {:else}
        {#each visibleItems as item, i (item as any['id'] ?? i)}
          <slot {item}>
            <tr>
              {#each fields as f, fi}
                <td class:text-right={rightAlignIndices.has(fi)}>{get(item, f)}</td>
              {/each}
            </tr>
          </slot>
        {/each}
        {#if renderMax < items.length}
          <tr>
            <td colspan={columns.length} style="height: {window.innerHeight}px">
              <Spinner class="py-24"/>
            </td>
          </tr>
        {/if}
      {/if}
    {:else}
      <tr>
        <td colspan={columns.length}><Spinner/></td>
      </tr>
    {/if}
    </tbody>
    {#if items}
      <slot name="tfoot"/>
    {/if}
  </table>
</div>

<style lang="postcss">
  @reference '../global.css';

  table {
    @apply w-full border-separate border-spacing-0 text-sm;
  }

  table :global(th), table :global(td) {
    @apply px-4 py-2.5 align-middle border-b border-stone-100;
  }

  table :global(tbody tr:last-child td) {
    @apply border-b-0;
  }

  table :global(tbody tr:hover td) {
    @apply bg-stone-50/70;
  }

  thead th {
    @apply h-10 py-0 whitespace-nowrap bg-stone-50 text-xs font-medium text-stone-500 border-b-stone-200 select-none;
  }

  thead th:first-child {
    @apply rounded-tl-lg;
  }

  thead th:last-child {
    @apply rounded-tr-lg;
  }

  table :global(th:last-child), table :global(td:last-child:not(:first-child)) {
    text-align: right;
  }

  th.sortable {
    @apply cursor-pointer hover:text-stone-800;
  }

  th :global(.sort-icon) {
    @apply opacity-0 transition-opacity;
  }

  th.sortable:hover :global(.sort-icon) {
    @apply opacity-50;
  }

  th.sorted {
    @apply text-stone-800;
  }

  th.sorted :global(.sort-icon) {
    @apply opacity-100;
  }

  .empty {
    @apply py-12 text-center text-stone-400;
  }
</style>
