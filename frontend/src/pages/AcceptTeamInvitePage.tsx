import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { api } from '../api/client';
import { AuthLayout } from '../components/layouts';
import { Button, FormError } from '../components/ui';
import { tokenFromUrl } from '../lib/forms';

export default function AcceptTeamInvitePage() {
  const [token] = useState(tokenFromUrl);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const accept = useMutation({
    mutationFn: () => api<{ weddingId: string }>('/team-invitations/accept', { method: 'POST', body: { token } }),
    onSuccess: async ({ weddingId }) => {
      await queryClient.invalidateQueries({ queryKey: ['weddings'] });
      navigate(`/app/casamentos/${weddingId}`);
    },
  });

  return (
    <AuthLayout title="Convite para a equipe" footer={<Link to="/app">Agora não</Link>}>
      <p>Ao aceitar, você passa a ver os convidados e a programação deste casamento.</p>
      <FormError message={token ? accept.error?.message : 'Este link está incompleto. Abra-o de novo pelo e-mail.'} />
      <Button busy={accept.isPending} disabled={!token} onClick={() => accept.mutate()}>Aceitar convite</Button>
    </AuthLayout>
  );
}
