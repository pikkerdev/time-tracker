<script lang="ts">
  import {changeLang, lang, langs, t} from 'i18n'
  import {logout, user} from 'src/stores/auth'
  import {debi, debiInvoicesUrl} from 'src/stores/debi'
  import {activePath, Link} from '@keksworks/svelte-tiny-router'
  import {fade} from 'svelte/transition'
  import Logo from 'src/layout/Logo.svelte'
  import UserAvatar from 'src/layout/UserAvatar.svelte'
  import Icon from 'src/icons/Icon.svelte'
  import Button from 'src/components/Button.svelte'

  let open = false

  $: home = $user.isCustomer ? '/timeentries' : '/entry'
  $: links = [
    !$user.isCustomer && ['/entry', t.nav.logTime, 'timer'],
    ['/timeentries', t.timeEntries.title, 'list'],
    ['/projects', t.projects.title, 'code-folder'],
    ($user.isAdmin || $user.isInternal) && ['/customers', t.customers.title, 'building'],
    $user.isAdmin && [$debi?.enabled ? debiInvoicesUrl($debi) : '/invoices', t.invoices.title, 'document'],
    $user.isAdmin && ['/users', t.users.title, 'users']
  ].filter(Boolean) as [string, string, string][]

  const linkClass = 'flex h-9 items-center gap-2.5 rounded-md px-2.5 text-sm transition-colors'
  const inactiveClass = 'text-stone-600 hover:bg-stone-200/50 hover:text-ink'

  function isActive(path: string, to: string) {
    return path.startsWith(to) || to == '/projects' && /^\/customers\/.+\/projects/.test(path)
  }
</script>

<div class="sticky top-0 z-20 flex h-14 items-center justify-between border-b border-stone-200 bg-white/95 px-4 backdrop-blur lg:hidden">
  <Link to={home}><Logo/></Link>
  <Button class="ghost -mr-2" icon="burger" title={t.nav.menu} onclick={() => open = true}/>
</div>

{#if open}
  <div class="fixed inset-0 z-30 bg-stone-900/30 lg:hidden" transition:fade={{duration: 150}} onclick={() => open = false} role="presentation"></div>
{/if}

<aside class="fixed inset-y-0 left-0 z-40 flex w-64 flex-col border-r border-stone-200 bg-stone-50 transition-transform duration-200
              lg:sticky lg:top-0 lg:z-auto lg:h-screen lg:w-60 lg:translate-x-0 {open ? 'translate-x-0 shadow-xl' : '-translate-x-full'}">
  <div class="flex h-14 items-center justify-between px-5 lg:h-16">
    <Link to={home} onclick={() => open = false}><Logo/></Link>
    <Button class="ghost -mr-2 lg:hidden" size="sm" icon="x" title={t.general.close} onclick={() => open = false}/>
  </div>

  <nav class="flex flex-1 flex-col gap-0.5 overflow-y-auto px-3 py-2">
    {#each links as [to, label, icon]}
      {@const active = isActive($activePath, to)}
      {#if to.startsWith('/')}
        <Link {to} onclick={() => open = false} aria-current={active ? 'page' : undefined}
              class="{linkClass} {active ? 'bg-white font-medium text-ink shadow-xs ring-1 ring-stone-200' : inactiveClass}">
          <Icon name={icon} class="size-4 {active ? 'text-gold-dark' : 'text-stone-400'}"/>
          {label}
        </Link>
      {:else}
        <a href={to} target="_blank" title={t.debi.open} onclick={() => open = false} class="{linkClass} {inactiveClass}">
          <Icon name={icon} class="size-4 text-stone-400"/>
          {label}
          <Icon name="external-link" class="ml-auto size-3.5 text-stone-400"/>
        </a>
      {/if}
    {/each}
  </nav>

  <div class="border-t border-stone-200 p-3">
    <div class="flex items-center gap-2.5 px-1.5 py-1">
      <UserAvatar user={$user}/>
      <div class="min-w-0 flex-1 leading-tight">
        <div class="truncate text-[13px] font-medium text-ink">{$user.name}</div>
        <div class="truncate text-xs text-stone-500">{$user.email}</div>
      </div>
      <Button class="ghost" size="sm" icon="logout" title={t.login.logout} onclick={logout}/>
    </div>
    <div class="mt-2 flex gap-1 px-1.5">
      {#each langs as l}
        <button onclick={() => changeLang(l)} class="rounded px-1.5 py-0.5 text-xs font-medium uppercase {l == lang ? 'bg-stone-200/70 text-ink' : 'text-stone-400 hover:text-ink'}">{l}</button>
      {/each}
    </div>
  </div>
</aside>
