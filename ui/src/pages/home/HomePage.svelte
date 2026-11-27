<script lang="ts">
  import LoginPage from 'src/pages/login/LoginPage.svelte'
  import {user} from 'src/stores/auth'
</script>

{#if !$user}
  <LoginPage/>
{/if}
