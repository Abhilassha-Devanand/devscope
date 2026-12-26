export const TARGET_ROLES = [
  'Java Developer',
  'Backend Developer',
  'Full-stack Developer',
  'Frontend Developer',
  'Software Engineer',
  'Data Analyst',
  'Data Scientist',
  'Machine Learning Engineer',
];

export const SKILL_CATEGORY_LABELS = {
  PROGRAMMING_LANGUAGES: 'Programming Languages',
  FRONTEND_DEVELOPMENT: 'Frontend Development',
  BACKEND_DEVELOPMENT: 'Backend Development',
  DATABASE_MANAGEMENT: 'Database Management',
  DSA: 'Data Structures & Algorithms',
  DATA_VISUALIZATION: 'Data Visualization & BI',
  DATA_SCIENCE_AI: 'Data Science & AI/ML',
  SOFTWARE_ENGINEERING: 'Software Engineering',
  CLOUD_DEVOPS: 'Cloud & DevOps',
  TESTING: 'Testing',
  SYSTEM_DESIGN: 'System Design',
};

export function formatCategoryLabel(key) {
  if (!key) return '';
  if (SKILL_CATEGORY_LABELS[key]) return SKILL_CATEGORY_LABELS[key];
  return String(key)
    .toLowerCase()
    .split('_')
    .filter(Boolean)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ');
}

export const PROFICIENCY_LEVELS = [
  { value: 'BEGINNER', label: 'Beginner' },
  { value: 'INTERMEDIATE', label: 'Intermediate' },
  { value: 'ADVANCED', label: 'Advanced' },
  { value: 'EXPERT', label: 'Expert' },
];

export const PLATFORM_LABELS = {
  GITHUB: 'GitHub',
  LEETCODE: 'LeetCode',
  CODEFORCES: 'Codeforces',
  GEEKSFORGEEKS: 'GeeksforGeeks',
  HACKERRANK: 'HackerRank',
};

export const PLATFORM_PHASES = {
  GITHUB: 'Phase 2',
  LEETCODE: 'Phase 3',
  CODEFORCES: 'Phase 3',
  GEEKSFORGEEKS: 'Phase 3',
  HACKERRANK: 'Phase 3',
};

export function formatRelativeTime(iso) {
  if (!iso) return 'Never';
  const date = new Date(iso);
  const diffSec = Math.floor((Date.now() - date.getTime()) / 1000);
  if (diffSec < 60) return 'Just now';
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
  return date.toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

export function extractApiError(error, fallback = 'Something went wrong. Please try again.') {
  if (!error) return fallback;
  const data = error?.response?.data;
  if (data?.message) return data.message;
  if (error.code === 'ERR_NETWORK') return 'Cannot reach the DevScope backend API. Ensure Spring Boot is running on port 8080.';
  return error.message || fallback;
}
