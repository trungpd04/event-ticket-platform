import { useEffect, useState } from 'react';

// material-ui
import Alert from '@mui/material/Alert';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogTitle from '@mui/material/DialogTitle';
import Divider from '@mui/material/Divider';
import FormControl from '@mui/material/FormControl';
import Grid from '@mui/material/Grid';
import InputLabel from '@mui/material/InputLabel';
import MenuItem from '@mui/material/MenuItem';
import OutlinedInput from '@mui/material/OutlinedInput';
import Paper from '@mui/material/Paper';
import Radio from '@mui/material/Radio';
import Select from '@mui/material/Select';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';

// third-party
import { useIntl } from 'react-intl';
import { useNavigate, useParams } from 'react-router-dom';

// project-imports
import { openSnackbar } from 'api/snackbar';
import AdminCard from 'features/admin/components/AdminCard';
import StatusBadge from 'features/admin/components/StatusBadge';
import {
  getEventDetail,
  getEventStatusOptions,
  getFeePolicies,
  updateEventStatus
} from 'features/admin/api/admin';

// types
import { AdminEventDetail, EventStatus, FeePolicy, OptionSetValue } from 'features/admin/types/admin';
import { formatDateTime } from 'utils/format';

// ==============================|| EVENT APPROVAL DETAIL PAGE ||============================== //

const formatPercent = (rate?: number) => `${Number(((rate ?? 0) * 100).toFixed(2))}%`;
const formatVnd = (amount?: number) => `${(amount ?? 0).toLocaleString('vi-VN')}đ`;

export default function EventApprovalDetailPage() {
  const intl = useIntl();
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [event, setEvent] = useState<AdminEventDetail | null>(null);
  const [feePolicies, setFeePolicies] = useState<FeePolicy[]>([]);
  const [statusOptions, setStatusOptions] = useState<OptionSetValue[]>([]);
  const [selectedStatus, setSelectedStatus] = useState<EventStatus>('PENDING_REVIEW');
  const [selectedFeePolicyId, setSelectedFeePolicyId] = useState<number | ''>('');
  const [rejectionReason, setRejectionReason] = useState('');
  const [reasonError, setReasonError] = useState(false);
  const [saving, setSaving] = useState(false);
  const [feeDialogOpen, setFeeDialogOpen] = useState(false);

  const loadEvent = async () => {
    const eventData = await getEventDetail(Number(id));
    setEvent(eventData);
    setSelectedStatus(eventData.status);
    setSelectedFeePolicyId(eventData.feePolicyId || '');
    setRejectionReason(eventData.rejectionReason || '');
  };

  useEffect(() => {
    const load = async () => {
      try {
        const [, policies, options] = await Promise.all([loadEvent(), getFeePolicies(), getEventStatusOptions()]);
        setFeePolicies(policies);
        setStatusOptions(options);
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
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, intl]);

  const selectedPolicy = feePolicies.find((p) => p.id === Number(selectedFeePolicyId));

  const handleSave = async () => {
    if (selectedStatus === 'REJECTED' && !rejectionReason.trim()) {
      setReasonError(true);
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.rejectionReasonRequired' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
      return;
    }

    setSaving(true);
    try {
      await updateEventStatus(Number(id), {
        status: selectedStatus,
        feePolicyId: selectedFeePolicyId ? Number(selectedFeePolicyId) : undefined,
        rejectionReason: selectedStatus === 'REJECTED' ? rejectionReason.trim() : undefined
      });
      await loadEvent();
      setReasonError(false);
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'admin.events.statusUpdated' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);
    } catch (err: any) {
      openSnackbar({
        open: true,
        message: err?.message || intl.formatMessage({ id: 'admin.events.statusUpdateError' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setSaving(false);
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
      <Stack direction="row" alignItems="center" justifyContent="space-between" spacing={2} mb={3} flexWrap="wrap">
        <Stack direction="row" alignItems="center" spacing={2}>
          <Button variant="outlined" color="secondary" onClick={() => navigate('/admin/events/approval')}>
            {intl.formatMessage({ id: 'admin.common.back' })}
          </Button>
          <Typography variant="h3">{event.title}</Typography>
        </Stack>
        <StatusBadge status={event.status} />
      </Stack>

      <Stack spacing={3}>
        {event.status === 'REJECTED' && (
          <Alert severity="error">
            <strong>{intl.formatMessage({ id: 'admin.events.currentRejectedReason' })}:</strong>{' '}
            {event.rejectionReason || '-'}
          </Alert>
        )}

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
            {intl.formatMessage({ id: 'admin.events.reviewTitle', defaultMessage: 'Duyệt sự kiện & chính sách phí' })}
          </Typography>
          <Stack spacing={3}>
            <FormControl fullWidth>
              <InputLabel id="status-label">{intl.formatMessage({ id: 'admin.events.status' })}</InputLabel>
              <Select
                labelId="status-label"
                value={selectedStatus}
                onChange={(e) => setSelectedStatus(e.target.value as EventStatus)}
                input={<OutlinedInput label={intl.formatMessage({ id: 'admin.events.status' })} />}
              >
                {statusOptions.map((opt) => (
                  <MenuItem key={opt.code} value={opt.value || opt.code}>
                    <Stack direction="row" spacing={1.5} alignItems="center">
                      {opt.color && (
                        <Box sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: opt.color }} />
                      )}
                      <span>{opt.name}</span>
                    </Stack>
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            {selectedStatus === 'REJECTED' && (
              <TextField
                fullWidth
                multiline
                minRows={3}
                label={intl.formatMessage({ id: 'admin.events.rejectionReason' })}
                placeholder={intl.formatMessage({ id: 'admin.events.rejectionReasonPlaceholder' })}
                value={rejectionReason}
                onChange={(e) => {
                  setRejectionReason(e.target.value);
                  if (e.target.value.trim()) setReasonError(false);
                }}
                error={reasonError}
                helperText={
                  reasonError
                    ? intl.formatMessage({ id: 'admin.events.rejectionReasonRequired' })
                    : intl.formatMessage({ id: 'admin.events.rejectionReasonHint' })
                }
                required
              />
            )}

            <Divider />

            <Box>
              <Typography variant="subtitle1" fontWeight={600} mb={1.5}>
                {intl.formatMessage({ id: 'admin.events.assignFeePolicy' })}
              </Typography>
              <Paper variant="outlined" sx={{ p: 2, borderRadius: 2 }}>
                <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ sm: 'center' }} spacing={2}>
                  <Box>
                    <Typography variant="caption" color="text.secondary">
                      {intl.formatMessage({ id: 'admin.events.feePolicyCurrent' })}
                    </Typography>
                    {selectedPolicy ? (
                      <>
                        <Stack direction="row" spacing={1} alignItems="center" mt={0.5}>
                          <Typography variant="h6">{selectedPolicy.name}</Typography>
                          {selectedPolicy.isDefault && (
                            <Chip size="small" color="primary" label={intl.formatMessage({ id: 'admin.events.defaultBadge' })} />
                          )}
                        </Stack>
                        <Typography variant="body2" color="secondary.800">
                          {intl.formatMessage({ id: 'admin.events.commissionRateLabel' })}:{' '}
                          <strong>{formatPercent(selectedPolicy.organizerCommissionRate)}</strong>
                          {' • '}
                          {intl.formatMessage({ id: 'admin.events.customerFeeLabel' })}:{' '}
                          {selectedPolicy.customerFeeRate || selectedPolicy.customerFlatFee
                            ? `${formatPercent(selectedPolicy.customerFeeRate)} + ${formatVnd(selectedPolicy.customerFlatFee)}`
                            : intl.formatMessage({ id: 'admin.events.freeFee' })}
                        </Typography>
                      </>
                    ) : (
                      <Typography color="secondary.800">-</Typography>
                    )}
                  </Box>
                  <Button variant="outlined" onClick={() => setFeeDialogOpen(true)}>
                    {intl.formatMessage({ id: 'admin.events.feePolicyViewDetail' })}
                  </Button>
                </Stack>
              </Paper>
            </Box>

            <Stack direction="row" justifyContent="flex-end">
              <Button variant="contained" size="large" onClick={handleSave} disabled={saving} sx={{ minWidth: 200 }}>
                {saving ? intl.formatMessage({ id: 'organizer.events.loading' }) : intl.formatMessage({ id: 'admin.events.save' })}
              </Button>
            </Stack>
          </Stack>
        </AdminCard>
      </Stack>

      <Dialog open={feeDialogOpen} onClose={() => setFeeDialogOpen(false)} maxWidth="md" fullWidth>
        <DialogTitle>{intl.formatMessage({ id: 'admin.events.feePolicyDialogTitle' })}</DialogTitle>
        <DialogContent dividers>
          <Typography variant="body2" color="text.secondary" mb={2}>
            {intl.formatMessage({ id: 'admin.events.feePolicyDialogSubtitle' })}
          </Typography>
          <Stack spacing={2}>
            {feePolicies.map((policy) => {
              const isSelected = Number(selectedFeePolicyId) === policy.id;
              const customerFeeText =
                policy.customerFeeRate || policy.customerFlatFee
                  ? `${formatPercent(policy.customerFeeRate)} + ${formatVnd(policy.customerFlatFee)}`
                  : intl.formatMessage({ id: 'admin.events.freeFee' });
              return (
                <Paper
                  key={policy.id}
                  variant="outlined"
                  onClick={() => {
                    setSelectedFeePolicyId(policy.id);
                    setFeeDialogOpen(false);
                  }}
                  sx={{
                    p: 2,
                    cursor: 'pointer',
                    borderColor: isSelected ? 'primary.main' : 'divider',
                    borderWidth: isSelected ? 2 : 1,
                    '&:hover': { borderColor: 'primary.main' }
                  }}
                >
                  <Stack direction="row" spacing={2} alignItems="flex-start">
                    <Radio checked={isSelected} value={policy.id} sx={{ p: 0, mt: 0.5 }} />
                    <Box flex={1}>
                      <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap" mb={1}>
                        <Typography variant="h6">{policy.name}</Typography>
                        {policy.isDefault && (
                          <Chip size="small" color="primary" label={intl.formatMessage({ id: 'admin.events.defaultBadge' })} />
                        )}
                        {!policy.isActive && (
                          <Chip size="small" color="default" label={intl.formatMessage({ id: 'admin.events.inactiveBadge' })} />
                        )}
                      </Stack>
                      <Grid container spacing={2}>
                        <Grid size={{ xs: 12, sm: 4 }}>
                          <Typography variant="caption" color="text.secondary" display="block">
                            {intl.formatMessage({ id: 'admin.events.commissionRateLabel' })}
                          </Typography>
                          <Typography variant="body1" fontWeight={600} color="primary">
                            {formatPercent(policy.organizerCommissionRate)}
                          </Typography>
                        </Grid>
                        <Grid size={{ xs: 12, sm: 8 }}>
                          <Typography variant="caption" color="text.secondary" display="block">
                            {intl.formatMessage({ id: 'admin.events.customerFeeLabel' })}
                          </Typography>
                          <Typography variant="body1" fontWeight={600}>
                            {customerFeeText}
                          </Typography>
                        </Grid>
                      </Grid>
                    </Box>
                  </Stack>
                </Paper>
              );
            })}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setFeeDialogOpen(false)} color="secondary">
            {intl.formatMessage({ id: 'admin.common.close', defaultMessage: 'Đóng' })}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
