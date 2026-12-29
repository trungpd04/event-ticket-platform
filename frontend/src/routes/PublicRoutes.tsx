import { lazy } from 'react';

// project-imports
import Loadable from 'components/Loadable';
import PublicLayout from 'features/public/layout/PublicLayout';
import AuthGuard from 'utils/route-guard/AuthGuard';
import RoleGuard from 'utils/route-guard/RoleGuard';

// render - public pages
const HomePage = Loadable(lazy(() => import('features/public/pages/HomePage')));
const EventsPage = Loadable(lazy(() => import('features/public/pages/EventsPage')));
const EventDetailPage = Loadable(lazy(() => import('features/public/pages/EventDetailPage')));
const CheckoutPage = Loadable(lazy(() => import('features/booking/pages/CheckoutPage')));
const PaymentSuccessPage = Loadable(lazy(() => import('features/booking/pages/PaymentSuccessPage')));
const MyOrdersPage = Loadable(lazy(() => import('features/booking/pages/MyOrdersPage')));
const OrderDetailPage = Loadable(lazy(() => import('features/booking/pages/OrderDetailPage')));
const MyFavoritesPage = Loadable(lazy(() => import('features/public/pages/MyFavoritesPage')));

// ==============================|| PUBLIC ROUTES ||============================== //

const PublicRoutes = {
  path: '/',
  element: <PublicLayout />,
  children: [
    {
      path: '/',
      element: <HomePage />
    },
    {
      path: 'events',
      element: <EventsPage />
    },
    {
      path: 'events/:id',
      element: <EventDetailPage />
    },
    {
      path: 'checkout',
      element: (
        <AuthGuard>
          <CheckoutPage />
        </AuthGuard>
      )
    },
    {
      path: 'payment/success',
      element: (
        <AuthGuard>
          <PaymentSuccessPage />
        </AuthGuard>
      )
    },
    {
      path: 'my-orders',
      element: (
        <AuthGuard>
          <MyOrdersPage />
        </AuthGuard>
      )
    },
    {
      path: 'my-favorites',
      element: (
        <RoleGuard roles={['CUSTOMER']}>
          <MyFavoritesPage />
        </RoleGuard>
      )
    },
    {
      path: 'my-orders/:orderId',
      element: (
        <AuthGuard>
          <OrderDetailPage />
        </AuthGuard>
      )
    }
  ]
};

export default PublicRoutes;
