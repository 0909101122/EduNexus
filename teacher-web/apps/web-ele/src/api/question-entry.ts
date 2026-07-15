import { requestClient } from '#/api/request';

export interface QuestionPayload {
  id?: string;
  title: string;
  stem: string;
  options?: Array<{ content: string; label: string }>;
  answer?: string | string[];
  difficulty?: number;
  type?: string;
  chapterId?: string;
  knowledgePointIds?: string[];
  attachments?: string[];
  draft?: boolean;
}

export const questionEntryApi = {
  save(payload: QuestionPayload) {
    return requestClient.post('/api/question-bank/save', payload);
  },
  saveDraft(payload: QuestionPayload) {
    return requestClient.post('/api/question-bank/save-draft', payload);
  },
  uploadImage(formData: FormData) {
    return requestClient.post('/api/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  getById(id: string) {
    return requestClient.get(`/api/question-bank/${id}`);
  },
  /**
   * AI 建议知识点
   * 返回：[{ id: string, name: string, score?: number }]
   */
  suggestKnowledgePoints(stem: string) {
    return requestClient.post('/api/ai/knowledge-link/suggest', { stem });
  },
};

export default questionEntryApi;
