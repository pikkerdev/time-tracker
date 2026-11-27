import {render} from '@testing-library/svelte'
import UserAvatar from './UserAvatar.svelte'

describe('UserAvatar', () => {
  it('renders initials', () => {
    const {container} = render(UserAvatar, {user: {name: 'Jane Doe', email: 'jane@test.ee'}})
    expect(container.querySelector('.avatar')!.textContent).to.eq('JD')
  })

  it('renders image', () => {
    const {container} = render(UserAvatar, {user: {name: 'Jane Doe', email: 'jane@test.ee', avatarUrl: 'https://img.test/a.png'}})
    expect(container.querySelector('img.avatar')!.getAttribute('src')).to.eq('https://img.test/a.png')
  })
})
