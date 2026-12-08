import { useCallback, useEffect, useState } from 'react';
import Button from '@mui/material/Button';
import Card from '@mui/material/Card';
import CardContent from '@mui/material/CardContent';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useIntl } from 'react-intl';
import { openSnackbar } from 'api/snackbar';
import CheckerForm from 'features/organizer/components/checkers/CheckerForm';
import CheckerTable from 'features/organizer/components/checkers/CheckerTable';
import { createOrganizerChecker, getOrganizerCheckers, updateOrganizerCheckerStatus } from 'features/organizer/api/organizer';
import { Checker, CreateCheckerPayload } from 'types/organizer';

export default function OrganizerCheckerManagementPage() {
  const intl = useIntl();
  const [checkers, setCheckers] = useState<Checker[]>([]);
  const [loading, setLoading] = useState(true);
  const [formOpen, setFormOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [updatingId, setUpdatingId] = useState<number | null>(null);
  const notify = useCallback(
    (id: string, color: 'success' | 'error') =>
      openSnackbar({ open: true, message: intl.formatMessage({ id }), variant: 'alert', alert: { color } } as any),
    [intl]
  );
  const load = useCallback(async () => {
    setLoading(true);
    try {
      setCheckers(await getOrganizerCheckers());
    } catch {
      notify('organizer.checkers.loadError', 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);
  useEffect(() => {
    void load();
  }, [load]);
  const create = async (payload: CreateCheckerPayload) => {
    setSubmitting(true);
    try {
      await createOrganizerChecker(payload);
      setFormOpen(false);
      await load();
      notify('organizer.checkers.createSuccess', 'success');
    } catch {
      notify('organizer.checkers.createError', 'error');
    } finally {
      setSubmitting(false);
    }
  };
  const toggle = async (checker: Checker) => {
    setUpdatingId(checker.id);
    try {
      await updateOrganizerCheckerStatus(checker.id, checker.status === 'ACTIVE' ? 'BANNED' : 'ACTIVE');
      await load();
      notify('organizer.checkers.statusSuccess', 'success');
    } catch {
      notify('organizer.checkers.statusError', 'error');
    } finally {
      setUpdatingId(null);
    }
  };
  return (
    <Stack spacing={3}>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ sm: 'center' }} spacing={2}>
        <div>
          <Typography variant="h3">{intl.formatMessage({ id: 'organizer.checkers.title' })}</Typography>
          <Typography color="text.secondary">{intl.formatMessage({ id: 'organizer.checkers.subtitle' })}</Typography>
        </div>
        <Button variant="contained" onClick={() => setFormOpen(true)}>
          {intl.formatMessage({ id: 'organizer.checkers.add' })}
        </Button>
      </Stack>
      <Card variant="outlined">
        <CardContent>
          {loading ? (
            <Typography textAlign="center" py={4}>
              {intl.formatMessage({ id: 'admin.common.loading' })}
            </Typography>
          ) : (
            <CheckerTable checkers={checkers} updatingId={updatingId} onToggleStatus={toggle} />
          )}
        </CardContent>
      </Card>
      <CheckerForm open={formOpen} submitting={submitting} onClose={() => setFormOpen(false)} onSubmit={create} />
    </Stack>
  );
}
