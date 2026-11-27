<script lang="ts">
  import type {User} from 'src/api/types'

  export let user: Pick<User, 'name' | 'email' | 'avatarUrl'>

  $: initials = (user.name || user.email || '').split(/[@._\-\s]+/).filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase() || '?'
</script>

{#if user.avatarUrl}
  <img src={user.avatarUrl} alt="" class="avatar size-7 shrink-0 rounded-full object-cover {$$props.class ?? ''}">
{:else}
  <span class="avatar flex size-7 shrink-0 items-center justify-center rounded-full bg-stone-200 text-[11px] font-semibold text-stone-600 {$$props.class ?? ''}">{initials}</span>
{/if}
