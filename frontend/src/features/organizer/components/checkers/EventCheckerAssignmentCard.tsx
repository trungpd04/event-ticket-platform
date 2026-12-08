import { useCallback, useEffect, useMemo, useState } from 'react';
import Button from '@mui/material/Button';
import Card from '@mui/material/Card';
import CardContent from '@mui/material/CardContent';
import FormControl from '@mui/material/FormControl';
import InputLabel from '@mui/material/InputLabel';
import List from '@mui/material/List';
import ListItem from '@mui/material/ListItem';
import ListItemText from '@mui/material/ListItemText';
import MenuItem from '@mui/material/MenuItem';
import Select from '@mui/material/Select';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useIntl } from 'react-intl';
import { openSnackbar } from 'api/snackbar';
import { assignEventChecker, getEventCheckers, getOrganizerCheckers, removeEventChecker } from 'features/organizer/api/organizer';
import { Checker, EventCheckerAssignment } from 'types/organizer';

export default function EventCheckerAssignmentCard({ eventId }: { eventId: number }) {
  const intl = useIntl();
  const [checkers, setCheckers] = useState<Checker[]>([]);
  const [assignments, setAssignments] = useState<EventCheckerAssignment[]>([]);
  const [selectedId, setSelectedId] = useState<number | ''>('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const notify = useCallback(
    (id: string, color: 'success' | 'error') =>
      openSnackbar({ open: true, message: intl.formatMessage({ id }), variant: 'alert', alert: { color } } as any),
    [intl]
  );
  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [pool, assigned] = await Promise.all([getOrganizerCheckers(), getEventCheckers(eventId)]);
      setCheckers(pool);
      setAssignments(assigned);
    } catch {
      notify('organizer.checkers.assignmentLoadError', 'error');
    } finally {
      setLoading(false);
    }
  }, [eventId, notify]);
  useEffect(() => {
    void load();
  }, [load]);
  const available = useMemo(() => {
    const assignedIds = new Set(assignments.map((item) => item.checkerId));
    return checkers.filter((checker) => checker.status === 'ACTIVE' && !assignedIds.has(checker.id));
  }, [assignments, checkers]);
  const assign = async () => {
    if (!selectedId) return;
    setSaving(true);
    try {
      await assignEventChecker(eventId, Number(selectedId));
      setSelectedId('');
      await load();
      notify('organizer.checkers.assignSuccess', 'success');
    } catch {
      notify('organizer.checkers.assignError', 'error');
    } finally {
      setSaving(false);
    }
  };
  const remove = async (checkerId: number) => {
    setSaving(true);
    try {
      await removeEventChecker(eventId, checkerId);
      await load();
      notify('organizer.checkers.removeSuccess', 'success');
    } catch {
      notify('organizer.checkers.removeError', 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card variant="outlined" sx={{ mt: 3 }}>
      <CardContent>
        <Typography variant="h5" fontWeight={700}>
          {intl.formatMessage({ id: 'organizer.checkers.assignmentTitle' })}
        </Typography>
        <Typography color="text.secondary" sx={{ mb: 2 }}>
          {intl.formatMessage({ id: 'organizer.checkers.assignmentSubtitle' })}
        </Typography>
        {loading ? (
          <Typography py={2}>{intl.formatMessage({ id: 'admin.common.loading' })}</Typography>
        ) : (
          <>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <FormControl fullWidth size="small">
                <InputLabel id="event-checker-label">{intl.formatMessage({ id: 'organizer.checkers.select' })}</InputLabel>
                <Select
                  labelId="event-checker-label"
                  label={intl.formatMessage({ id: 'organizer.checkers.select' })}
                  value={selectedId}
                  onChange={(event) => setSelectedId(Number(event.target.value))}
                >
                  {available.map((checker) => (
                    <MenuItem key={checker.id} value={checker.id}>
                      {checker.fullName} — {checker.email}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
              <Button variant="contained" disabled={!selectedId || saving} onClick={assign}>
                {intl.formatMessage({ id: 'organizer.checkers.assign' })}
              </Button>
            </Stack>
            {!checkers.length && (
              <Typography color="text.secondary" mt={2}>
                {intl.formatMessage({ id: 'organizer.checkers.createFirst' })}
              </Typography>
            )}
            <List disablePadding sx={{ mt: 2 }}>
              {!assignments.length && (
                <Typography color="text.secondary">{intl.formatMessage({ id: 'organizer.checkers.noAssignment' })}</Typography>
              )}
              {assignments.map((item) => (
                <ListItem
                  key={item.id}
                  divider
                  disableGutters
                  secondaryAction={
                    <Button color="error" disabled={saving} onClick={() => remove(item.checkerId)}>
                      {intl.formatMessage({ id: 'organizer.checkers.remove' })}
                    </Button>
                  }
                >
                  <ListItemText primary={item.checkerFullName} secondary={item.checkerEmail} />
                </ListItem>
              ))}
            </List>
          </>
        )}
      </CardContent>
    </Card>
  );
}
