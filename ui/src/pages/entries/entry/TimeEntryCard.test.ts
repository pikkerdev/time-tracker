import {render} from '@testing-library/svelte'
import TimeEntryCard from './TimeEntryCard.svelte'
import {ProjectMemberRole, type TimeEntryView} from 'src/api/types'

it('renders entry', () => {
  const entry: TimeEntryView = {customerName: 'Acme', projectName: 'Alpha', userName: 'Jane',
    entry: {id: '1', projectId: '2', userId: '3', date: '2026-11-02', hours: 1.5, hourlyRate: 50, activity: 'Development', description: 'Login page', role: ProjectMemberRole.DEVELOPER, storyIds: ['123456789']}}
  const {container} = render(TimeEntryCard, {entry})
  const text = container.querySelector('.entry')!.textContent
  expect(text).to.contain('1.5')
  expect(text).to.contain('Development')
  expect(text).to.contain('Acme · Alpha')
  expect(text).to.contain('#123456789')
})
