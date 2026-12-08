import Button from '@mui/material/Button';
import Chip from '@mui/material/Chip';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import Typography from '@mui/material/Typography';
import { useIntl } from 'react-intl';
import { Checker } from 'types/organizer';

interface CheckerTableProps {
  checkers: Checker[];
  updatingId: number | null;
  onToggleStatus: (checker: Checker) => void;
}

export default function CheckerTable({ checkers, updatingId, onToggleStatus }: CheckerTableProps) {
  const intl = useIntl();
  if (!checkers.length) {
    return (
      <Typography color="text.secondary" textAlign="center" py={4}>
        {intl.formatMessage({ id: 'organizer.checkers.empty' })}
      </Typography>
    );
  }
  return (
    <TableContainer>
      <Table>
        <TableHead>
          <TableRow>
            <TableCell>{intl.formatMessage({ id: 'organizer.checkers.fullName' })}</TableCell>
            <TableCell>{intl.formatMessage({ id: 'organizer.checkers.email' })}</TableCell>
            <TableCell>{intl.formatMessage({ id: 'organizer.checkers.phone' })}</TableCell>
            <TableCell>{intl.formatMessage({ id: 'organizer.checkers.status' })}</TableCell>
            <TableCell align="right">{intl.formatMessage({ id: 'admin.common.actions' })}</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {checkers.map((checker) => {
            const active = checker.status === 'ACTIVE';
            return (
              <TableRow key={checker.id}>
                <TableCell>{checker.fullName}</TableCell>
                <TableCell>{checker.email}</TableCell>
                <TableCell>{checker.phone || '-'}</TableCell>
                <TableCell>
                  <Chip
                    size="small"
                    color={active ? 'success' : 'error'}
                    label={intl.formatMessage({ id: active ? 'organizer.checkers.active' : 'organizer.checkers.banned' })}
                  />
                </TableCell>
                <TableCell align="right">
                  <Button variant="text" disabled={updatingId === checker.id} onClick={() => onToggleStatus(checker)}>
                    {intl.formatMessage({ id: active ? 'organizer.checkers.ban' : 'organizer.checkers.activate' })}
                  </Button>
                </TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableContainer>
  );
}
