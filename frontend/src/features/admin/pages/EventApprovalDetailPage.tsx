import { useEffect, useState } from 'react';

// material-ui
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Card from '@mui/material/Card';
import CardContent from '@mui/material/CardContent';
import Chip from '@mui/material/Chip';
import FormControl from '@mui/material/FormControl';
import Grid from '@mui/material/Grid';
import InputLabel from '@mui/material/InputLabel';
import MenuItem from '@mui/material/MenuItem';
import OutlinedInput from '@mui/material/OutlinedInput';
import Select from '@mui/material/Select';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';

// third-party
import { useIntl } from 'react-intl';
import { useNavigate, useParams } from 'react-router-dom';

// project-imports
import { openSnackbar } from 'api/snackbar';
import AdminCard from 'features/admin/components/AdminCard';
import { getEventDetail, getFeePolicies, updateEventFeePolicy, updateEventStatus } from 'features/admin/api/admin';

// types
import { AdminEventDetail, EventStatus, FeePolicy } from 'features/admin/types/admin';
import { formatCurrency, formatDateTime } from 'utils/format';

// ==============================|| EVENT APPROVAL DETAIL PAGE ||============================== //

export default function EventApprovalDetailPage() {
  const intl = useIntl();
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [event, setEvent] = useState<AdminEventDetail | null>(null);
  const [feePolicies, setFeePolicies] = useState<FeePolicy[]>([]);
  const [selectedStatus, setSelectedStatus] = useState<EventStatus>('PENDING_REVIEW');
  const [selectedFeePolicyId, setSelectedFeePolicyId] = useState<number | ''>('');
  const [savingStatus, setSavingStatus] = useState(false);
  const [savingFeePolicy, setSavingFeePolicy] = useState(false);

  useEffect(() => {
    const load = async () => {
      try {
        const [eventData, policies] = await Promise.all([getEventDetail(Number(id)), getFeePolicies()]);
        setEvent(eventData);
        setSelectedStatus(eventData.status);
        setSelectedFeePolicyId(eventData.feePolicyId || '');
        setFeePolicies(policies);
      } catch {
        openSnackbar({
          open: true,
          message: intl.formatMessage({ id: 'admin.events.loadError' }),
          variant: 'alert',
          alert: { color: 'error' }
        } as any);
      }
    };
    load();
  }, [id, intl]);

  const handleSaveStatus = async () => {
    setSavingStatus(true);
    try {
      await updateEventStatus(Number(id), { status: selectedStatus });
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.statusUpdated' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.statusUpdateError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setSavingStatus(false);
    }
  };

  const handleSaveFeePolicy = async () => {
    if (!selectedFeePolicyId) return;
    setSavingFeePolicy(true);
    try {
      await updateEventFeePolicy(Number(id), { feePolicyId: Number(selectedFeePolicyId) });
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.feePolicyUpdated' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.feePolicyUpdateError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setSavingFeePolicy(false);
    }
  };

  if (!event) {
    return (
      <Typography color="secondary.800" textAlign="center" py={4}>
        {intl.formatMessage({ id: 'admin.common.loading' })}
      </Typography>
    );
  }

  return (
    <Box>
      <Stack direction="row" alignItems="center" spacing={2} mb={3}>
        <Button variant="outlined" color="secondary" onClick={() => navigate('/admin/events/approval')}>
          {intl.formatMessage({ id: 'admin.common.back' })}
        </Button>
        <Typography variant="h3">{event.title}</Typography>
      </Stack>

      <Stack spacing={3}>
        <AdminCard>
          <Typography variant="h5" mb={2}>
            {intl.formatMessage({ id: 'admin.events.detail' })}
          </Typography>
          <Stack spacing={1} color="secondary.800">
            <Typography>
              <strong>{intl.formatMessage({ id: 'admin.events.location' })}:</strong> {event.location}
            </Typography>
            <Typography>
              <strong>{intl.formatMessage({ id: 'admin.events.startTime' })}:</strong> {formatDateTime(event.startTime, intl.locale)}
            </Typography>
            <Typography>
              <strong>{intl.formatMessage({ id: 'admin.events.endTime' })}:</strong> {formatDateTime(event.endTime, intl.locale)}
            </Typography>
            <Typography>
              <strong>{intl.formatMessage({ id: 'admin.events.category' })}:</strong> {event.category?.name || '-'}
            </Typography>
          </Stack>
        </AdminCard>

        <AdminCard>
          <Typography variant="h5" mb={2}>
            {intl.formatMessage({ id: 'admin.events.images' })}
          </Typography>
          <Grid container spacing={2}>
            {[
              { label: intl.formatMessage({ id: 'admin.events.thumbnailImage' }), url: event.thumbnailUrl },
              { label: intl.formatMessage({ id: 'admin.events.bannerImage' }), url: event.bannerUrl }
            ].map(({ label, url }) => (
              <Grid key={label} size={{ xs: 12, md: 6 }}>
                <Typography variant="subtitle1" fontWeight={600} mb={1}>
                  {label}
                </Typography>
                <Box
                  sx={{
                    width: '100%',
                    height: 220,
                    border: 1,
                    borderColor: 'divider',
                    borderRadius: 1,
                    overflow: 'hidden',
                    bgcolor: 'background.default',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center'
                  }}
                >
                  {url ? (
                    <Box component="img" src={url} alt={label} sx={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                  ) : (
                    <Typography color="secondary.800">{intl.formatMessage({ id: 'admin.events.imageUnavailable' })}</Typography>
                  )}
                </Box>
              </Grid>
            ))}
          </Grid>
        </AdminCard>

        <AdminCard>
          <Typography variant="h5" mb={2}>
            {intl.formatMessage({ id: 'admin.events.updateStatus' })}
          </Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems="flex-start">
            <FormControl fullWidth>
              <InputLabel id="status-label">{intl.formatMessage({ id: 'admin.events.status' })}</InputLabel>
              <Select
                labelId="status-label"
                value={selectedStatus}
                onChange={(e) => setSelectedStatus(e.target.value as EventStatus)}
                input={<OutlinedInput label={intl.formatMessage({ id: 'admin.events.status' })} />}
              >
                <MenuItem value="PENDING_REVIEW">{intl.formatMessage({ id: 'admin.status.pendingReview' })}</MenuItem>
                <MenuItem value="PUBLISHED">{intl.formatMessage({ id: 'admin.status.published' })}</MenuItem>
                <MenuItem value="CLOSED">{intl.formatMessage({ id: 'admin.status.closed' })}</MenuItem>
              </Select>
            </FormControl>
            <Button variant="contained" onClick={handleSaveStatus} disabled={savingStatus}>
              {intl.formatMessage({ id: 'admin.events.save' })}
            </Button>
          </Stack>
        </AdminCard>

        <AdminCard>
          <Typography variant="h5" mb={2}>
            {intl.formatMessage({ id: 'admin.events.assignFeePolicy' })}
          </Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems="flex-start">
            <FormControl fullWidth>
              <InputLabel id="fee-policy-label">{intl.formatMessage({ id: 'admin.feePolicies.title' })}</InputLabel>
              <Select
                labelId="fee-policy-label"
                value={selectedFeePolicyId}
                onChange={(e) => setSelectedFeePolicyId(e.target.value as number)}
                input={<OutlinedInput label={intl.formatMessage({ id: 'admin.feePolicies.title' })} />}
              >
                {feePolicies.map((policy) => (
                  <MenuItem key={policy.id} value={policy.id}>
                    {policy.name} — {intl.formatMessage({ id: 'admin.feePolicies.commissionRate' })}:{' '}
                    {(Number(policy.organizerCommissionRate) * 100).toLocaleString(intl.locale, { maximumFractionDigits: 2 })}% —{' '}
                    {intl.formatMessage({ id: 'admin.feePolicies.customerFeeRate' })}:{' '}
                    {(Number(policy.customerFeeRate) * 100).toLocaleString(intl.locale, { maximumFractionDigits: 2 })}% —{' '}
                    {intl.formatMessage({ id: 'admin.feePolicies.customerFlatFee' })}: {formatCurrency(policy.customerFlatFee, intl.locale)}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
            <Button variant="contained" onClick={handleSaveFeePolicy} disabled={savingFeePolicy || !selectedFeePolicyId}>
              {intl.formatMessage({ id: 'admin.events.save' })}
            </Button>
          </Stack>

          {selectedFeePolicyId &&
            (() => {
              const policy = feePolicies.find((item) => item.id === Number(selectedFeePolicyId));
              if (!policy) return null;

              return (
                <Card variant="outlined" sx={{ mt: 2, bgcolor: 'background.default' }}>
                  <CardContent>
                    <Stack spacing={1.5}>
                      <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap" useFlexGap>
                        <Typography variant="h6" fontWeight={700}>
                          {policy.name}
                        </Typography>
                        {policy.isDefault && (
                          <Chip size="small" color="primary" label={intl.formatMessage({ id: 'admin.feePolicies.isDefault' })} />
                        )}
                        <Chip
                          size="small"
                          color={policy.isActive ? 'success' : 'default'}
                          label={
                            policy.isActive
                              ? intl.formatMessage({ id: 'admin.feePolicies.isActive' })
                              : intl.formatMessage({ id: 'admin.feePolicies.inactive', defaultMessage: 'Inactive' })
                          }
                        />
                      </Stack>
                      <Grid container spacing={2}>
                        <Grid size={{ xs: 12, md: 4 }}>
                          <Typography variant="body2" color="text.secondary">
                            {intl.formatMessage({ id: 'admin.feePolicies.commissionRate' })}
                          </Typography>
                          <Typography variant="h6" fontWeight={800}>
                            {(Number(policy.organizerCommissionRate) * 100).toLocaleString(intl.locale, { maximumFractionDigits: 2 })}%
                          </Typography>
                        </Grid>
                        <Grid size={{ xs: 12, md: 4 }}>
                          <Typography variant="body2" color="text.secondary">
                            {intl.formatMessage({ id: 'admin.feePolicies.customerFeeRate' })}
                          </Typography>
                          <Typography variant="h6" fontWeight={800}>
                            {(Number(policy.customerFeeRate) * 100).toLocaleString(intl.locale, { maximumFractionDigits: 2 })}%
                          </Typography>
                        </Grid>
                        <Grid size={{ xs: 12, md: 4 }}>
                          <Typography variant="body2" color="text.secondary">
                            {intl.formatMessage({ id: 'admin.feePolicies.customerFlatFee' })}
                          </Typography>
                          <Typography variant="h6" fontWeight={800}>
                            {formatCurrency(policy.customerFlatFee, intl.locale)}
                          </Typography>
                        </Grid>
                      </Grid>
                    </Stack>
                  </CardContent>
                </Card>
              );
            })()}
        </AdminCard>
      </Stack>
    </Box>
  );
}
