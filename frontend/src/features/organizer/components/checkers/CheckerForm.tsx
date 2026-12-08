import { useEffect, useState } from 'react';
import Button from '@mui/material/Button';
import Dialog from '@mui/material/Dialog';
import DialogActions from '@mui/material/DialogActions';
import DialogContent from '@mui/material/DialogContent';
import DialogTitle from '@mui/material/DialogTitle';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import { useIntl } from 'react-intl';
import { CreateCheckerPayload } from 'types/organizer';

interface CheckerFormProps {
  open: boolean;
  submitting: boolean;
  onClose: () => void;
  onSubmit: (payload: CreateCheckerPayload) => Promise<void>;
}

const initialForm: CreateCheckerPayload = { email: '', password: '', fullName: '', phone: '' };

export default function CheckerForm({ open, submitting, onClose, onSubmit }: CheckerFormProps) {
  const intl = useIntl();
  const [form, setForm] = useState<CreateCheckerPayload>(initialForm);
  useEffect(() => {
    if (!open) setForm(initialForm);
  }, [open]);
  const update = (field: keyof CreateCheckerPayload, value: string) => setForm((previous) => ({ ...previous, [field]: value }));
  const close = () => {
    if (submitting) return;
    setForm(initialForm);
    onClose();
  };
  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    await onSubmit({ ...form, email: form.email.trim(), fullName: form.fullName.trim(), phone: form.phone?.trim() });
  };

  return (
    <Dialog open={open} onClose={close} maxWidth="sm" fullWidth>
      <DialogTitle>{intl.formatMessage({ id: 'organizer.checkers.add' })}</DialogTitle>
      <form onSubmit={submit}>
        <DialogContent>
          <Stack spacing={2} mt={1}>
            <TextField
              label={intl.formatMessage({ id: 'organizer.checkers.fullName' })}
              value={form.fullName}
              onChange={(e) => update('fullName', e.target.value)}
              required
              fullWidth
            />
            <TextField
              type="email"
              label={intl.formatMessage({ id: 'organizer.checkers.email' })}
              value={form.email}
              onChange={(e) => update('email', e.target.value)}
              required
              fullWidth
            />
            <TextField
              type="password"
              label={intl.formatMessage({ id: 'organizer.checkers.password' })}
              value={form.password}
              onChange={(e) => update('password', e.target.value)}
              inputProps={{ minLength: 8 }}
              required
              fullWidth
            />
            <TextField
              label={intl.formatMessage({ id: 'organizer.checkers.phone' })}
              value={form.phone}
              onChange={(e) => update('phone', e.target.value)}
              fullWidth
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={close} color="secondary" disabled={submitting}>
            {intl.formatMessage({ id: 'admin.common.cancel' })}
          </Button>
          <Button type="submit" variant="contained" disabled={submitting}>
            {intl.formatMessage({ id: 'admin.common.save' })}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
