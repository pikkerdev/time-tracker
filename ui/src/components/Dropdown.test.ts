import {fireEvent, render} from '@testing-library/svelte'
import Dropdown from './Dropdown.svelte'

it('opens menu on click', async () => {
  const {container} = render(Dropdown, {title: 'More'})
  expect(container.querySelector('[role=menu]')).to.be.null
  await fireEvent.click(container.querySelector('button')!)
  expect(container.querySelector('[role=menu]')).to.exist
})
