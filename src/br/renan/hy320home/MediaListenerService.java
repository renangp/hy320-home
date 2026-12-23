package br.renan.hy320home;

import android.service.notification.NotificationListenerService;

/** Servico vazio: so existe para o Android permitir ler a sessao
 * de midia ativa (musica tocando) apos o usuario liberar o acesso
 * a notificacoes para a launcher. Nao le nem guarda notificacoes. */
public class MediaListenerService extends NotificationListenerService {
}
