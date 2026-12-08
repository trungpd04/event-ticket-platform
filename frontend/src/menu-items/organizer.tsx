// assets
import { CalendarTick, MoneySend, Profile2User, Ticket2 } from 'iconsax-reactjs';

// type
import { NavItemType } from 'types/menu';

// ==============================|| MENU ITEMS - ORGANIZER ||============================== //

const organizer: NavItemType = {
  id: 'group-organizer',
  title: 'organizer',
  type: 'group',
  roles: ['ORGANIZER'],
  children: [
    {
      id: 'organizer-events',
      title: 'organizer.events.title',
      type: 'item',
      url: '/organizer/events',
      end: true,
      icon: CalendarTick
    },
    {
      id: 'organizer-create-event',
      title: 'organizer.events.create',
      type: 'item',
      url: '/organizer/events/create',
      end: true,
      icon: Ticket2
    },
    {
      id: 'organizer-finance',
      title: 'organizer.finance.title',
      type: 'item',
      url: '/organizer/finance',
      end: true,
      icon: MoneySend
    },
    {
      id: 'organizer-checkers',
      title: 'organizer.checkers.title',
      type: 'item',
      url: '/organizer/checkers',
      end: true,
      icon: Profile2User
    }
  ]
};

export default organizer;
