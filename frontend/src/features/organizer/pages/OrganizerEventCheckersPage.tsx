import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useIntl } from 'react-intl';
import { useNavigate, useParams } from 'react-router-dom';
import EventCheckerAssignmentCard from 'features/organizer/components/checkers/EventCheckerAssignmentCard';

export default function OrganizerEventCheckersPage() {
  const intl = useIntl();
  const navigate = useNavigate();
  const { eventId } = useParams();
  const id = Number(eventId);

  if (!Number.isInteger(id) || id <= 0) {
    return (
      <Stack spacing={2} alignItems="flex-start">
        <Typography variant="h3">{intl.formatMessage({ id: 'organizer.checkers.invalidEvent' })}</Typography>
        <Button variant="outlined" onClick={() => navigate('/organizer/events')}>
          {intl.formatMessage({ id: 'admin.common.back' })}
        </Button>
      </Stack>
    );
  }

  return (
    <Stack spacing={2}>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ sm: 'center' }} spacing={2}>
        <div>
          <Typography variant="h3">{intl.formatMessage({ id: 'organizer.checkers.assignmentTitle' })}</Typography>
          <Typography color="text.secondary">{intl.formatMessage({ id: 'organizer.checkers.eventLabel' }, { eventId: id })}</Typography>
        </div>
        <Button variant="outlined" onClick={() => navigate('/organizer/events')}>
          {intl.formatMessage({ id: 'admin.common.back' })}
        </Button>
      </Stack>
      <EventCheckerAssignmentCard eventId={id} />
    </Stack>
  );
}
