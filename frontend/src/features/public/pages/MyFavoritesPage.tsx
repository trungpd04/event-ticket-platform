import { useCallback, useEffect, useState } from 'react';

import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Card from '@mui/material/Card';
import CardContent from '@mui/material/CardContent';
import CircularProgress from '@mui/material/CircularProgress';
import Container from '@mui/material/Container';
import Grid from '@mui/material/Grid';
import IconButton from '@mui/material/IconButton';
import Pagination from '@mui/material/Pagination';
import Stack from '@mui/material/Stack';
import Tooltip from '@mui/material/Tooltip';
import Typography from '@mui/material/Typography';
import { Heart } from 'iconsax-reactjs';
import { useIntl } from 'react-intl';
import { Link as RouterLink } from 'react-router-dom';

import { openSnackbar } from 'api/snackbar';
import EventCard from 'components/event/EventCard';
import { getMyFavorites, removeFavorite } from 'features/public/api/favorites';
import { Event } from 'types/organizer';

const PAGE_SIZE = 12;

export default function MyFavoritesPage() {
  const intl = useIntl();
  const [events, setEvents] = useState<Event[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);
  const [removingId, setRemovingId] = useState<number | null>(null);

  const loadFavorites = useCallback(async (currentPage: number) => {
    setLoading(true);
    setLoadError(false);
    try {
      const response = await getMyFavorites({ page: currentPage, size: PAGE_SIZE });
      setEvents(response.content);
      setTotalPages(response.totalPages);
    } catch {
      setEvents([]);
      setTotalPages(0);
      setLoadError(true);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadFavorites(page);
  }, [loadFavorites, page]);

  const handleRemove = async (event: Event) => {
    setRemovingId(event.id);
    try {
      await removeFavorite(event.id);
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'myFavorites.removeSuccess', defaultMessage: 'Event removed from your favorites.' }),
        variant: 'alert',
        alert: { color: 'success' }
      } as any);

      if (events.length === 1 && page > 0) setPage((currentPage) => currentPage - 1);
      else loadFavorites(page);
    } catch {
      openSnackbar({
        open: true,
        message: intl.formatMessage({ id: 'myFavorites.removeError', defaultMessage: 'Could not remove this event.' }),
        variant: 'alert',
        alert: { color: 'error' }
      } as any);
    } finally {
      setRemovingId(null);
    }
  };

  return (
    <Box sx={{ bgcolor: '#0b0b0c', color: 'common.white', minHeight: '70vh', pt: { xs: 12, md: 16 }, pb: { xs: 7, md: 12 } }}>
      <Container maxWidth="xl">
        <Stack spacing={1} sx={{ mb: 4 }}>
          <Typography variant="h2" fontWeight={800}>
            {intl.formatMessage({ id: 'myFavorites.title', defaultMessage: 'My favorite events' })}
          </Typography>
          <Typography color="rgba(255,255,255,.62)">
            {intl.formatMessage({ id: 'myFavorites.description', defaultMessage: 'Events you have saved for later.' })}
          </Typography>
        </Stack>

        {loading && (
          <Stack alignItems="center" justifyContent="center" sx={{ minHeight: 240 }}>
            <CircularProgress color="primary" />
          </Stack>
        )}

        {!loading && loadError && (
          <Card sx={{ bgcolor: '#181719', color: 'common.white', border: '1px solid #302c32' }}>
            <CardContent>
              <Stack alignItems="center" spacing={2} py={3}>
                <Typography color="rgba(255,255,255,.7)">
                  {intl.formatMessage({ id: 'myFavorites.loadError', defaultMessage: 'Could not load your favorite events.' })}
                </Typography>
                <Button variant="outlined" onClick={() => loadFavorites(page)}>
                  {intl.formatMessage({ id: 'myFavorites.retry', defaultMessage: 'Try again' })}
                </Button>
              </Stack>
            </CardContent>
          </Card>
        )}

        {!loading && !loadError && events.length === 0 && (
          <Card sx={{ bgcolor: '#181719', color: 'common.white', border: '1px solid #302c32' }}>
            <CardContent>
              <Stack alignItems="center" spacing={2} py={4}>
                <Heart size={36} color="#d580f2" variant="Bulk" />
                <Typography variant="h5" fontWeight={700}>
                  {intl.formatMessage({ id: 'myFavorites.empty', defaultMessage: 'You have not saved any events yet.' })}
                </Typography>
                <Button component={RouterLink} to="/events" variant="contained">
                  {intl.formatMessage({ id: 'myFavorites.browseEvents', defaultMessage: 'Explore events' })}
                </Button>
              </Stack>
            </CardContent>
          </Card>
        )}

        {!loading && !loadError && events.length > 0 && (
          <>
            <Grid container spacing={3}>
              {events.map((event) => (
                <Grid key={event.id} size={{ xs: 12, sm: 6, md: 4, lg: 3 }}>
                  <Box sx={{ position: 'relative' }}>
                    <EventCard event={event} />
                    <Tooltip title={intl.formatMessage({ id: 'myFavorites.remove', defaultMessage: 'Remove from favorites' })}>
                      <span>
                        <IconButton
                          aria-label={intl.formatMessage(
                            { id: 'myFavorites.removeEvent', defaultMessage: 'Remove {title} from favorites' },
                            { title: event.title }
                          )}
                          onClick={() => handleRemove(event)}
                          disabled={removingId === event.id}
                          sx={{
                            position: 'absolute',
                            top: 12,
                            right: 12,
                            zIndex: 1,
                            color: 'error.light',
                            bgcolor: 'rgba(0,0,0,.68)',
                            '&:hover': { bgcolor: 'rgba(0,0,0,.86)' }
                          }}
                        >
                          {removingId === event.id ? <CircularProgress size={20} color="inherit" /> : <Heart size={20} variant="Bulk" />}
                        </IconButton>
                      </span>
                    </Tooltip>
                  </Box>
                </Grid>
              ))}
            </Grid>

            {totalPages > 1 && (
              <Stack alignItems="center" mt={4}>
                <Pagination
                  count={totalPages}
                  page={page + 1}
                  onChange={(_, value) => setPage(value - 1)}
                  color="primary"
                  shape="rounded"
                />
              </Stack>
            )}
          </>
        )}
      </Container>
    </Box>
  );
}
