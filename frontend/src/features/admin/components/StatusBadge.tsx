// material-ui
import Chip from '@mui/material/Chip';
import { useIntl } from 'react-intl';

// types
import { EventStatus } from '../types/admin';

// ==============================|| STATUS BADGE ||============================== //

interface StatusBadgeProps {
  status: EventStatus;
}

export default function StatusBadge({ status }: StatusBadgeProps) {
  const intl = useIntl();

  const config: Partial<Record<EventStatus, { color: 'default' | 'primary' | 'success' | 'error'; bg: string; label: string }>> = {
    PENDING: {
      color: 'default',
      bg: 'rgba(193, 79, 230, 0.08)',
      label: intl.formatMessage({ id: 'admin.status.pending' })
    },
    PENDING_REVIEW: {
      color: 'primary',
      bg: 'rgba(255, 152, 0, 0.08)',
      label: intl.formatMessage({ id: 'admin.status.pendingReview' })
    },
    PUBLISHED: {
      color: 'success',
      bg: 'rgba(76, 175, 80, 0.08)',
      label: intl.formatMessage({ id: 'admin.status.published' })
    },
    ONGOING: {
      color: 'primary',
      bg: 'rgba(193, 79, 230, 0.08)',
      label: intl.formatMessage({ id: 'admin.status.ongoing' })
    },
    CLOSED: {
      color: 'error',
      bg: 'rgba(244, 67, 54, 0.08)',
      label: intl.formatMessage({ id: 'admin.status.closed' })
    },
    REJECTED: {
      color: 'error',
      bg: 'rgba(244, 67, 54, 0.12)',
      label: intl.formatMessage({ id: 'admin.status.rejected', defaultMessage: 'Từ chối' })
    }
  };

  const { color, bg, label } = config[status] || { color: 'default' as const, bg: 'rgba(158, 158, 158, 0.12)', label: status };

  return (
    <Chip
      label={label}
      color={color}
      size="small"
      sx={{
        bgcolor: bg,
        fontWeight: 500,
        textTransform: 'capitalize'
      }}
    />
  );
}
