import { useCallback, useEffect, useMemo, useState } from 'react';

// material-ui
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Divider from '@mui/material/Divider';
import FormControl from '@mui/material/FormControl';
import InputLabel from '@mui/material/InputLabel';
import MenuItem from '@mui/material/MenuItem';
import OutlinedInput from '@mui/material/OutlinedInput';
import Select from '@mui/material/Select';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';

// third-party
import { useIntl } from 'react-intl';

// project-imports
import { openSnackbar } from 'api/snackbar';
import { assignEventChecker, getCheckers, getEventCheckers, removeEventChecker } from 'features/admin/api/admin';
import AdminCard from 'features/admin/components/AdminCard';

// types
import { Checker, EventCheckerAssignment } from 'features/admin/types/admin';

interface EventCheckerAssignmentCardProps {
  eventId: number;
}

export default function EventCheckerAssignmentCard({ eventId }: EventCheckerAssignmentCardProps) {
  const intl = useIntl();
  const [checkers, setCheckers] = useState<Checker[]>([]);
  const [assignments, setAssignments] = useState<EventCheckerAssignment[]>([]);
  const [selectedCheckerId, setSelectedCheckerId] = useState<number | ''>('');
  const [loading, setLoading] = useState(true);
  const [assigning, setAssigning] = useState(false);
  const [removingCheckerId, setRemovingCheckerId] = useState<number | null>(null);

  const loadCheckers = useCallback(async () => {
    setLoading(true);
    try {
      const [allCheckers, eventCheckers] = await Promise.all([getCheckers(), getEventCheckers(eventId)]);
      setCheckers(allCheckers);
      setAssignments(eventCheckers);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.checkers.loadError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setLoading(false);
    }
  }, [eventId, intl]);

  useEffect(() => {
    loadCheckers();
  }, [loadCheckers]);

  const availableCheckers = useMemo(() => {
    const assignedIds = new Set(assignments.map((assignment) => assignment.checkerId));
    return checkers.filter((checker) => checker.status === 'ACTIVE' && !assignedIds.has(checker.id));
  }, [assignments, checkers]);

  const handleAssign = async () => {
    if (!selectedCheckerId) return;
    setAssigning(true);
    try {
      const assignment = await assignEventChecker(eventId, Number(selectedCheckerId));
      setAssignments((current) => [...current, assignment]);
      setSelectedCheckerId('');
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.checkers.assignSuccess' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.checkers.assignError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setAssigning(false);
    }
  };

  const handleRemove = async (checkerId: number) => {
    setRemovingCheckerId(checkerId);
    try {
      await removeEventChecker(eventId, checkerId);
      setAssignments((current) => current.filter((assignment) => assignment.checkerId !== checkerId));
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.checkers.removeSuccess' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.checkers.removeError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setRemovingCheckerId(null);
    }
  };

  return (
    <AdminCard>
      <Typography variant="h5" mb={2}>
        {intl.formatMessage({ id: 'admin.events.checkers.title' })}
      </Typography>

      {loading ? (
        <Typography color="secondary.800">{intl.formatMessage({ id: 'admin.common.loading' })}</Typography>
      ) : (
        <Stack spacing={3}>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems="flex-start">
            <FormControl fullWidth disabled={availableCheckers.length === 0 || assigning}>
              <InputLabel id="event-checker-label">{intl.formatMessage({ id: 'admin.events.checkers.select' })}</InputLabel>
              <Select
                labelId="event-checker-label"
                value={selectedCheckerId}
                onChange={(event) => setSelectedCheckerId(event.target.value as number)}
                input={<OutlinedInput label={intl.formatMessage({ id: 'admin.events.checkers.select' })} />}
              >
                {availableCheckers.map((checker) => (
                  <MenuItem key={checker.id} value={checker.id}>
                    {checker.fullName} ({checker.email})
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
            <Button variant="contained" onClick={handleAssign} disabled={!selectedCheckerId || assigning} sx={{ minWidth: 140 }}>
              {assigning
                ? intl.formatMessage({ id: 'admin.events.checkers.assigning' })
                : intl.formatMessage({ id: 'admin.events.checkers.assign' })}
            </Button>
          </Stack>

          {availableCheckers.length === 0 && (
            <Typography color="secondary.800" variant="body2">
              {intl.formatMessage({ id: 'admin.events.checkers.noAvailable' })}
            </Typography>
          )}

          <Box>
            <Typography variant="subtitle1" fontWeight={600} mb={1}>
              {intl.formatMessage({ id: 'admin.events.checkers.assigned' }, { count: assignments.length })}
            </Typography>
            {assignments.length === 0 ? (
              <Typography color="secondary.800">{intl.formatMessage({ id: 'admin.events.checkers.empty' })}</Typography>
            ) : (
              <Stack divider={<Divider flexItem />}>
                {assignments.map((assignment) => (
                  <Stack
                    key={assignment.id}
                    direction={{ xs: 'column', sm: 'row' }}
                    alignItems={{ xs: 'flex-start', sm: 'center' }}
                    justifyContent="space-between"
                    spacing={1.5}
                    py={1.5}
                  >
                    <Box>
                      <Typography fontWeight={600}>{assignment.checkerFullName}</Typography>
                      <Typography color="secondary.800" variant="body2">
                        {assignment.checkerEmail}
                      </Typography>
                    </Box>
                    <Button
                      size="small"
                      variant="outlined"
                      color="error"
                      disabled={removingCheckerId === assignment.checkerId}
                      onClick={() => handleRemove(assignment.checkerId)}
                    >
                      {removingCheckerId === assignment.checkerId
                        ? intl.formatMessage({ id: 'admin.events.checkers.removing' })
                        : intl.formatMessage({ id: 'admin.events.checkers.remove' })}
                    </Button>
                  </Stack>
                ))}
              </Stack>
            )}
          </Box>
        </Stack>
      )}
    </AdminCard>
  );
}
