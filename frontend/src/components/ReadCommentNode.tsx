import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Flag, Trash2, UserRound } from 'lucide-react';
import type { CommentItem, CurrentUser } from '../types/forum';
import { useFeedback } from './feedback';
import { profilePathForUser } from '../utils/profilePath';
import { formatIndonesiaShortTime } from '../utils/time';
import { LazyRenderList } from './LazyRender';
import MentionTextarea from './MentionTextarea';
import MentionText from './MentionText';

export default function CommentNode({
    comment,
    user,
    depth,
    onReply,
    onDelete,
    onReport,
}: {
    comment: CommentItem;
    user: CurrentUser | null;
    depth: number;
    onReply: (parentId?: string, body?: string) => Promise<boolean>;
    onDelete: (commentId: string) => Promise<void>;
    onReport: (commentId: string) => Promise<void>;
}) {
    const feedback = useFeedback();
    const navigate = useNavigate();
    const [replyOpen, setReplyOpen] = useState(false);
    const [replyBody, setReplyBody] = useState('');
    const [replyPosting, setReplyPosting] = useState(false);
    const canDelete = Boolean(user && !comment.deleted && (user.role === 'ADMIN' || user.userID === comment.user?.userID));
    const depthTone = depth === 0 ? '#ff1744' : depth === 1 ? '#8b5cf6' : depth === 2 ? '#38bdf8' : '#555';

    const openCommentAuthor = () => {
        const path = profilePathForUser(comment.user?.userID, user?.userID);
        if (path) {
            navigate(path);
        }
    };

    const submitReply = async () => {
        if (!replyBody.trim()) return;
        setReplyPosting(true);
        try {
            const posted = await onReply(comment.id, replyBody);
            if (posted) {
                setReplyBody('');
                setReplyOpen(false);
            }
        } finally {
            setReplyPosting(false);
        }
    };

    return (
        <div className="relative pl-3 sm:pl-4" style={{ marginLeft: depth > 0 ? Math.min(depth, 4) * 10 : 0 }}>
            <div className="absolute bottom-0 left-0 top-0 w-px" style={{ backgroundColor: depthTone }} />
            <div className={`border-b border-l-2 p-4 ${comment.adminHighlighted ? 'border-l-[var(--app-accent)] bg-[var(--app-surface-2)]' : 'border-l-[var(--app-tertiary)] border-b-[var(--app-border)] bg-transparent'}`}>
                <div className="mb-3 flex flex-wrap items-start justify-between gap-3">
                    <button
                        type="button"
                        onClick={openCommentAuthor}
                        disabled={!comment.user?.userID}
                        className="flex min-w-0 items-center gap-3 text-left transition-all hover:text-[#ff1744] disabled:cursor-default"
                    >
                        <span className="h-9 w-9 flex-shrink-0 overflow-hidden rounded-full bg-[var(--app-surface-3)] transition-all">
                            {comment.user?.picture ? (
                                <img src={comment.user.picture} alt="" width={36} height={36} className="h-full w-full object-cover" referrerPolicy="no-referrer" />
                            ) : (
                                <span className="flex h-full w-full items-center justify-center text-[#777]"><UserRound size={15} /></span>
                            )}
                        </span>
                        <span className="min-w-0">
                            <span className="block truncate font-mono text-[11px] font-black uppercase text-white">{comment.user?.name || 'UNKNOWN'} {comment.user?.username ? <span className="text-[#666]">@{comment.user.username}</span> : null}</span>
                            <span className="block font-mono text-[9px] uppercase text-[#555]">{(comment.createdAt ? formatIndonesiaShortTime(comment.createdAt) : 'NO DATE')}</span>
                        </span>
                    </button>
                    <div className="flex flex-wrap gap-2">
                        <button
                            type="button"
                            onClick={() => void onReport(comment.id)}
                            className="flex items-center gap-1 px-2 py-1 font-mono text-[9px] font-black uppercase text-[var(--app-text-muted)] transition-all hover:text-[var(--app-accent)]"
                        >
                            <Flag size={12} />
                            Report
                        </button>
                        {canDelete && (
                            <button
                                type="button"
                                onClick={() => void onDelete(comment.id)}
                                className="flex items-center gap-1 px-2 py-1 font-mono text-[9px] font-black uppercase text-[var(--app-text-muted)] transition-all hover:text-[var(--app-accent)]"
                            >
                                <Trash2 size={12} />
                                Delete
                            </button>
                        )}
                    </div>
                </div>
                {comment.adminHighlighted && !comment.deleted && (
                    <span className="mb-2 inline-flex border border-[#ff1744] px-2 py-0.5 font-mono text-[9px] font-black uppercase text-[#ff1744]">
                        Admin Highlight
                    </span>
                )}
                <p className={`m-0 whitespace-pre-wrap border-t border-[var(--app-border)] pt-3 font-sans text-sm leading-7 ${comment.deleted ? 'text-[var(--app-text-dim)]' : 'text-[var(--app-text-soft)]'}`}>
                    <MentionText text={comment.body} />
                </p>
                {!comment.deleted && (
                    <button
                        type="button"
                        onClick={() => user ? setReplyOpen(!replyOpen) : feedback.toast('Guest hanya bisa membaca. Login dulu untuk membalas komentar.', 'info')}
                        className="mt-4 font-mono text-[10px] font-black uppercase text-[#ff1744] hover:text-white"
                    >
                        Reply
                    </button>
                )}
                {replyOpen && (
                    <div className="mt-3 flex flex-col gap-2">
                        <MentionTextarea
                            id={`reply-comment-${comment.id}`}
                            name={`replyComment-${comment.id}`}
                            value={replyBody}
                            onChange={setReplyBody}
                            disabled={replyPosting}
                            placeholder="Write reply..."
                            rows={3}
                            className="min-h-20 resize-y border border-[var(--app-border-soft)] bg-[var(--app-surface-2)] p-3 font-sans text-sm text-[var(--app-text)] outline-none focus:border-[var(--app-secondary)]"
                        />
                        <button
                            type="button"
                            onClick={() => void submitReply()}
                            disabled={!replyBody.trim() || replyPosting}
                            className="self-end border border-[#ff1744] px-4 py-1.5 font-mono text-[9px] font-black uppercase text-[#ff1744] hover:bg-[#ff1744] hover:text-white disabled:cursor-not-allowed disabled:border-[#333] disabled:text-[#444]"
                        >
                            {replyPosting ? 'Posting...' : 'Send Reply'}
                        </button>
                    </div>
                )}
            </div>
            {comment.replies?.length > 0 && (
                <LazyRenderList
                    items={comment.replies}
                    getKey={(reply) => reply.id}
                    estimateSize={190}
                    eagerCount={depth < 1 ? 2 : 1}
                    className="mt-3 space-y-3"
                    renderItem={(reply) => (
                        <CommentNode
                            comment={reply}
                            user={user}
                            depth={Math.min(depth + 1, 5)}
                            onReply={onReply}
                            onDelete={onDelete}
                            onReport={onReport}
                        />
                    )}
                />
            )}
        </div>
    );
}
