// assets
import { CalendarEdit, CalendarTick, Category2, Element3, MoneySend, ReceiptItem } from 'iconsax-reactjs';

// type
import { NavItemType } from 'types/menu';

// ==============================|| MENU ITEMS - ADMIN ||============================== //

const admin: NavItemType = {
  id: 'group-admin',
  title: 'admin',
  type: 'group',
  roles: ['ADMIN'],
  children: [
    {
      id: 'admin-dashboard',
      title: 'admin.dashboard',
      type: 'item',
      url: '/admin/dashboard',
      icon: Element3
    },
    {
      id: 'admin-event-approval',
      title: 'admin.eventApproval',
      type: 'item',
      url: '/admin/events/approval',
      icon: CalendarTick
    },
    {
      id: 'admin-event-update-requests',
      title: 'admin.eventUpdateRequest.title',
      type: 'item',
      url: '/admin/event-update-requests',
      icon: CalendarEdit
    },
    {
      id: 'admin-categories',
      title: 'admin.categories',
      type: 'item',
      url: '/admin/categories',
      icon: Category2
    },
    {
      id: 'admin-fee-policies',
      title: 'admin.feePolicies',
      type: 'item',
      url: '/admin/fee-policies',
      icon: ReceiptItem
    },
    {
      id: 'admin-payouts',
      title: 'admin.payouts',
      type: 'item',
      url: '/admin/payouts',
      icon: MoneySend
    }
  ]
};

export default admin;
