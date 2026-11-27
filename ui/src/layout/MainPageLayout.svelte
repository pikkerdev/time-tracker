<script lang="ts">
  import {t} from 'i18n'

  export let title = ''
  export let subtitle = ''
</script>

<svelte:head>
  <title>{title ? title + ' · ' : ''}{t.title}</title>
</svelte:head>

<main class="flex-1 px-4 py-6 sm:px-6 lg:px-10 lg:py-8">
  <div class="mx-auto max-w-7xl {$$props.class ?? ''}">
    {#if title || $$slots.title || $$slots['after-title']}
      <header class="mb-6 flex flex-wrap items-end justify-between gap-x-6 gap-y-3">
        <div class="min-w-0">
          <slot name="breadcrumb"/>
          {#if title}
            <h1>{title}</h1>
            {#if subtitle}<p class="mt-1 text-sm text-stone-500">{subtitle}</p>{/if}
          {:else}
            <slot name="title"/>
          {/if}
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <slot name="after-title"/>
        </div>
      </header>
    {/if}
    {#if $$slots.toolbar}
      <div class="mb-5 flex flex-wrap items-center gap-2">
        <slot name="toolbar"/>
      </div>
    {/if}
    <slot/>
  </div>
</main>
